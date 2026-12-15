package com.example.smartsocietyai.payment.service;

import com.example.smartsocietyai.apartment.entity.Apartment;
import com.example.smartsocietyai.apartment.repository.ApartmentRepository;
import com.example.smartsocietyai.auth.reposiotry.UserSocietyAccessRepository;
import com.example.smartsocietyai.common.security.CurrentUserService;
import com.example.smartsocietyai.payment.entity.Payment;
import com.example.smartsocietyai.payment.repository.PaymentRepository;
import com.example.smartsocietyai.payment.request.PaymentRequest;
import com.example.smartsocietyai.payment.response.PaymentResponse;
import com.example.smartsocietyai.payment.util.PaymentStatus;
import com.example.smartsocietyai.resident.repository.ResidentRepository;
import com.example.smartsocietyai.society.service.SocietyAuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final ResidentRepository residentRepository;
    private final CurrentUserService currentUserService;
    private final UserSocietyAccessRepository userSocietyAccessRepository;
    private final ApartmentRepository apartmentRepository;
    private final SocietyAuthorizationService societyAuthorizationService;


    @Transactional
    public PaymentResponse createPayment(PaymentRequest request) {

        Long userId = currentUserService.getCurrentUserId();

        Apartment apartment = apartmentRepository
                .findById(request.apartmentId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Apartment not found"));

        Long societyId = apartment.getSociety().getId();

        // Validate access before checking payment details
        societyAuthorizationService.validatePaymentCreationAccess(
                userId,
                societyId
        );


        // Duplicate payment check
        boolean alreadyExists =
                paymentRepository
                        .existsByApartment_IdAndBillingPeriodAndStatusNot(
                                apartment.getId(),
                                request.billingPeriod(),
                                PaymentStatus.CANCELLED
                        );

        if (alreadyExists) {
            throw new IllegalStateException(
                    "Maintenance payment already exists for apartment "
                            + apartment.getApartmentNumber()
                            + " for billing period "
                            + request.billingPeriod()
            );
        }

        // Verify society is active
        if (!Boolean.TRUE.equals(apartment.getSociety().getActive())) {
            throw new IllegalArgumentException(
                    "Cannot create payment for an inactive society");
        }

        // Verify authenticated user has access
        societyAuthorizationService.validatePaymentCreationAccess(
                userId,
                apartment.getSociety().getId()
        );

        // Validate amount
        if (request.amount() == null ||
                request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero");
        }

        if (request.description() == null ||
                request.description().isBlank()) {
            throw new IllegalArgumentException(
                    "Payment description is required");
        }

        if (request.dueDate() == null ||
                request.dueDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Due date cannot be in the past");
        }

        Payment payment = new Payment();
        payment.setApartment(apartment);
        payment.setAmount(request.amount());
        payment.setDescription(request.description());
        payment.setDueDate(request.dueDate());
        payment.setStatus(PaymentStatus.PENDING);
        payment.setBillingPeriod(request.billingPeriod());

        Payment saved = paymentRepository.save(payment);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> getPayments(
            Long apartmentId,
            Pageable pageable) {

        Long userId = currentUserService.getCurrentUserId();

        Apartment apartment = apartmentRepository.findById(apartmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Apartment not found"));

        Long societyId = apartment.getSociety().getId();

        // Validate society membership and allowed roles
        societyAuthorizationService.validateSocietyAccess(
                userId,
                societyId,
                List.of("ADMIN", "MANAGER", "RESIDENT")
        );

        // Check whether the user is an ADMIN or MANAGER
        boolean hasManagementAccess =
                userSocietyAccessRepository
                        .existsByUser_IdAndSociety_IdAndRoleInAndActiveTrue(
                                userId,
                                societyId,
                                List.of("ADMIN", "MANAGER")
                        );

        // Residents can access only their own apartment
        if (!hasManagementAccess) {
            residentRepository
                    .findByUser_IdAndApartment_IdAndActiveTrue(
                            userId,
                            apartmentId
                    )
                    .orElseThrow(() ->
                            new org.springframework.security.access.AccessDeniedException(
                                    "You cannot access payments for this apartment"
                            ));
        }

        return paymentRepository
                .findByApartment_Id(apartmentId, pageable)
                .map(this::toResponse);
    }

    @Transactional
    public PaymentResponse markAsPaid(Long paymentId) {

        Long userId = currentUserService.getCurrentUserId();

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Payment not found"));

        Apartment apartment = payment.getApartment();

        societyAuthorizationService.validateSocietyAccess(
                userId,
                apartment.getSociety().getId(),
                List.of("ADMIN", "MANAGER")
        );

        if (payment.getStatus() != PaymentStatus.PENDING &&
                payment.getStatus() != PaymentStatus.OVERDUE) {
            throw new IllegalArgumentException(
                    "Only pending or overdue payments can be paid");
        }
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(LocalDateTime.now());

        return toResponse(paymentRepository.save(payment));
    }

    private PaymentResponse toResponse(Payment payment) {

        Apartment apartment = payment.getApartment();

        return new PaymentResponse(
                payment.getId(),
                apartment.getId(),
                apartment.getApartmentNumber(),
                apartment.getSociety().getName(),
                payment.getAmount(),
                payment.getDescription(),
                payment.getStatus(),
                payment.getDueDate(),
                payment.getPaidAt()
        );
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getOverduePayments(Long societyId) {

        if (societyId == null || societyId <= 0) {
            throw new IllegalArgumentException("Invalid society ID");
        }

        Long userId = currentUserService.getCurrentUserId();

        societyAuthorizationService.validateSocietyAccess(
                userId,
                societyId,
                List.of("ADMIN", "MANAGER", "RESIDENT")
        );

        List<Payment> payments =
                paymentRepository.findByApartment_Society_IdAndStatus(
                        societyId,
                        PaymentStatus.OVERDUE
                );

        return payments.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Long getPendingPaymentCount(Long societyId) {

        if (societyId == null || societyId <= 0) {
            throw new IllegalArgumentException("Invalid society ID");
        }
        Long userId = currentUserService.getCurrentUserId();

        societyAuthorizationService.validateSocietyAccess(
                userId,
                societyId,
                List.of("ADMIN", "MANAGER", "RESIDENT")
        );

        return paymentRepository.countActivePaymentsBySocietyAndStatus(societyId, PaymentStatus.PENDING);
    }
}
