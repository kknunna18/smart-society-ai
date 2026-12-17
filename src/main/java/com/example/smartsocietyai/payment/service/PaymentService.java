package com.example.smartsocietyai.payment.service;

import com.example.smartsocietyai.apartment.entity.Apartment;
import com.example.smartsocietyai.apartment.repository.ApartmentRepository;
import com.example.smartsocietyai.common.security.CurrentUserService;
import com.example.smartsocietyai.payment.entity.Payment;
import com.example.smartsocietyai.payment.repository.PaymentRepository;
import com.example.smartsocietyai.payment.request.PaymentRequest;
import com.example.smartsocietyai.payment.response.PaymentResponse;
import com.example.smartsocietyai.payment.response.PaymentCollectionReportResponse;
import com.example.smartsocietyai.payment.util.PaymentStatus;
import com.example.smartsocietyai.resident.repository.ResidentRepository;
import com.example.smartsocietyai.society.service.SocietyAuthorizationService;
import com.example.smartsocietyai.society.util.SocietyRoles;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final ResidentRepository residentRepository;
    private final CurrentUserService currentUserService;
    private final ApartmentRepository apartmentRepository;
    private final SocietyAuthorizationService societyAuthorizationService;

    @Transactional
    public PaymentResponse createPayment(PaymentRequest request) {
        Long userId = currentUserService.getCurrentUserId();
        validatePaymentRequest(request);

        Apartment apartment = apartmentRepository.findById(request.apartmentId())
                .orElseThrow(() -> new IllegalArgumentException("Apartment not found"));

        if (!Boolean.TRUE.equals(apartment.getActive())
                || !Boolean.TRUE.equals(apartment.getSociety().getActive())) {
            throw new IllegalArgumentException("Cannot create a payment for an inactive apartment or society.");
        }

        Long societyId = apartment.getSociety().getId();
        societyAuthorizationService.validatePaymentCreationAccess(userId, societyId);

        boolean alreadyExists = paymentRepository
                .existsByApartment_IdAndBillingPeriodAndStatusNot(
                        apartment.getId(), request.billingPeriod(), PaymentStatus.CANCELLED);
        if (alreadyExists) {
            throw new IllegalStateException(
                    "Maintenance payment already exists for apartment "
                            + apartment.getApartmentNumber()
                            + " for billing period " + request.billingPeriod());
        }

        Payment payment = new Payment();
        payment.setApartment(apartment);
        payment.setAmount(request.amount());
        payment.setDescription(request.description().trim());
        payment.setDueDate(request.dueDate());
        payment.setStatus(PaymentStatus.PENDING);
        payment.setBillingPeriod(request.billingPeriod());
        return toResponse(paymentRepository.save(payment));
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> getPayments(Long apartmentId, Pageable pageable) {
        Long userId = currentUserService.getCurrentUserId();
        Apartment apartment = apartmentRepository.findById(apartmentId)
                .filter(Apartment::getActive)
                .orElseThrow(() -> new IllegalArgumentException("Apartment not found"));
        Long societyId = apartment.getSociety().getId();

        societyAuthorizationService.validateSocietyAccess(
                userId, societyId, SocietyRoles.ALL_MEMBERS);

        boolean managementAccess = societyAuthorizationService.hasSocietyAccess(
                userId, societyId, SocietyRoles.MANAGEMENT);
        if (!managementAccess) {
            residentRepository.findByUser_IdAndApartment_IdAndActiveTrue(userId, apartmentId)
                    .orElseThrow(() -> new AccessDeniedException(
                            "You cannot access payments for this apartment."));
        }

        return paymentRepository.findByApartment_Id(apartmentId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> getSocietyPayments(
            Long societyId, PaymentStatus status, Long apartmentId,
            LocalDate fromDate, LocalDate toDate, String search, Pageable pageable) {
        validateSocietyId(societyId);
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("From date cannot be after to date.");
        }
        Long userId = currentUserService.getCurrentUserId();
        societyAuthorizationService.validateSocietyAccess(
                userId, societyId, SocietyRoles.MANAGEMENT);
        return paymentRepository.findSocietyPayments(
                societyId, status, apartmentId, fromDate, toDate,
                search == null || search.isBlank() ? "" : search.trim(), pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public PaymentCollectionReportResponse getSocietyPaymentReport(
            Long societyId, LocalDate fromDate, LocalDate toDate) {
        validateSocietyId(societyId);
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("From date cannot be after to date.");
        }
        Long userId = currentUserService.getCurrentUserId();
        societyAuthorizationService.validateSocietyAccess(
                userId, societyId, SocietyRoles.MANAGEMENT);

        Object[] row = paymentRepository.getSocietyPaymentSummary(societyId, fromDate, toDate)
                .stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Society payment summary could not be calculated."));
        BigDecimal billed = (BigDecimal) row[0];
        BigDecimal collected = (BigDecimal) row[1];
        BigDecimal outstanding = (BigDecimal) row[2];
        BigDecimal overdue = (BigDecimal) row[3];
        long count = ((Number) row[4]).longValue();
        long paid = ((Number) row[5]).longValue();
        long pending = ((Number) row[6]).longValue();
        long overdueCount = ((Number) row[7]).longValue();
        BigDecimal rate = billed.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO
                : collected.multiply(BigDecimal.valueOf(100))
                    .divide(billed, 2, RoundingMode.HALF_UP);

        return new PaymentCollectionReportResponse(
                billed, collected, outstanding, overdue,
                count, paid, pending, overdueCount, rate);
    }

    @Transactional
    public PaymentResponse markAsPaid(Long paymentId) {
        Long userId = currentUserService.getCurrentUserId();
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));

        societyAuthorizationService.validateSocietyAccess(
                userId, payment.getApartment().getSociety().getId(), SocietyRoles.MANAGEMENT);

        if (payment.getStatus() != PaymentStatus.PENDING
                && payment.getStatus() != PaymentStatus.OVERDUE) {
            throw new IllegalArgumentException("Only pending or overdue payments can be paid.");
        }
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(LocalDateTime.now());
        return toResponse(paymentRepository.save(payment));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getOverduePayments(Long societyId) {
        validateSocietyId(societyId);
        Long userId = currentUserService.getCurrentUserId();
        societyAuthorizationService.validateSocietyAccess(
                userId, societyId, SocietyRoles.ALL_MEMBERS);

        List<Payment> payments;
        if (societyAuthorizationService.hasSocietyAccess(
                userId, societyId, SocietyRoles.MANAGEMENT)) {
            payments = paymentRepository.findActivePaymentsBySocietyAndStatus(
                    societyId, PaymentStatus.OVERDUE);
        } else {
            List<Long> apartmentIds = residentRepository
                    .findByUser_IdAndApartment_Society_IdAndActiveTrue(userId, societyId)
                    .stream()
                    .filter(resident -> Boolean.TRUE.equals(resident.getApartment().getActive()))
                    .map(resident -> resident.getApartment().getId())
                    .distinct()
                    .toList();
            payments = apartmentIds.isEmpty()
                    ? List.of()
                    : paymentRepository.findByApartment_IdInAndStatus(
                    apartmentIds, PaymentStatus.OVERDUE);
        }
        return payments.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Long getPendingPaymentCount(Long societyId) {
        validateSocietyId(societyId);
        Long userId = currentUserService.getCurrentUserId();
        societyAuthorizationService.validateSocietyAccess(
                userId, societyId, SocietyRoles.ALL_MEMBERS);

        if (societyAuthorizationService.hasSocietyAccess(
                userId, societyId, SocietyRoles.MANAGEMENT)) {
            return paymentRepository.countActivePaymentsBySocietyAndStatus(
                    societyId, PaymentStatus.PENDING);
        }

        List<Long> apartmentIds = residentRepository
                .findByUser_IdAndApartment_Society_IdAndActiveTrue(userId, societyId)
                .stream()
                .filter(resident -> Boolean.TRUE.equals(resident.getApartment().getActive()))
                .map(resident -> resident.getApartment().getId())
                .distinct()
                .toList();
        return apartmentIds.isEmpty()
                ? 0L
                : paymentRepository.countByApartment_IdInAndStatus(
                apartmentIds, PaymentStatus.PENDING);
    }

    private void validatePaymentRequest(PaymentRequest request) {
        if (request == null || request.apartmentId() == null || request.apartmentId() <= 0) {
            throw new IllegalArgumentException("A valid apartment ID is required.");
        }
        if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero.");
        }
        if (request.description() == null || request.description().isBlank()) {
            throw new IllegalArgumentException("Payment description is required.");
        }
        if (request.dueDate() == null || request.dueDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Due date cannot be in the past.");
        }
        if (request.billingPeriod() == null
                || !request.billingPeriod().matches("\\d{4}-(0[1-9]|1[0-2])")) {
            throw new IllegalArgumentException("Invalid billing period. Expected YYYY-MM.");
        }
    }

    private void validateSocietyId(Long societyId) {
        if (societyId == null || societyId <= 0) {
            throw new IllegalArgumentException("Invalid society ID.");
        }
    }

    private PaymentResponse toResponse(Payment payment) {
        Apartment apartment = payment.getApartment();
        return new PaymentResponse(
                payment.getId(), apartment.getId(), apartment.getApartmentNumber(),
                apartment.getSociety().getName(), payment.getAmount(),
                payment.getDescription(), payment.getStatus(),
                payment.getDueDate(), payment.getPaidAt(),
                payment.getCreatedAt(), payment.getBillingPeriod());
    }
}
