package com.example.smartsocietyai.payment.service;

import com.example.smartsocietyai.ai.dto.PendingPaymentActionSummary;
import com.example.smartsocietyai.apartment.entity.Apartment;
import com.example.smartsocietyai.apartment.service.ApartmentService;
import com.example.smartsocietyai.common.security.CurrentUserService;
import com.example.smartsocietyai.payment.entity.PendingPaymentAction;
import com.example.smartsocietyai.payment.exception.PaymentConfirmationExpiredException;
import com.example.smartsocietyai.payment.repository.PaymentRepository;
import com.example.smartsocietyai.payment.repository.PendingPaymentActionRepository;
import com.example.smartsocietyai.payment.request.PaymentRequest;
import com.example.smartsocietyai.payment.response.PaymentResponse;
import com.example.smartsocietyai.payment.util.PaymentStatus;
import com.example.smartsocietyai.payment.util.PendingPaymentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PendingPaymentService {

    private final PendingPaymentActionRepository pendingRepository;
    private final ApartmentService apartmentService;
    private final PaymentService paymentService;
    private final CurrentUserService currentUserService;
    private final PaymentRepository paymentRepository;

    @Transactional
    public PendingPaymentAction preparePayment(
            String conversationId,
            String apartmentNumber,
            Long societyId,
            BigDecimal amount,
            String description,
            LocalDate dueDate,
            String billingPeriod) {

        Long userId = currentUserService.getCurrentUserId();
        validatePaymentDetails(conversationId, apartmentNumber, societyId,
                amount, description, dueDate, billingPeriod);

        Apartment apartment = apartmentService.findAccessibleApartment(
                userId, apartmentNumber.trim(), societyId);

        if (paymentRepository.existsByApartment_IdAndBillingPeriodAndStatusNot(
                apartment.getId(), billingPeriod, PaymentStatus.CANCELLED)) {
            throw new IllegalStateException(
                    "A payment already exists for apartment " + apartmentNumber
                            + " for billing period " + billingPeriod);
        }

        if (pendingRepository.existsByApartment_IdAndBillingPeriodAndStatus(
                apartment.getId(), billingPeriod,
                PendingPaymentStatus.AWAITING_CONFIRMATION)) {
            throw new IllegalStateException(
                    "A payment confirmation is already pending for apartment "
                            + apartmentNumber + " for billing period " + billingPeriod);
        }

        PendingPaymentAction action = new PendingPaymentAction();
        action.setUserId(userId);
        action.setConversationId(conversationId);
        action.setApartment(apartment);
        action.setAmount(amount);
        action.setDescription(description.trim());
        action.setDueDate(dueDate);
        action.setStatus(PendingPaymentStatus.AWAITING_CONFIRMATION);
        action.setExpiresAt(LocalDateTime.now().plusMinutes(15));
        action.setBillingPeriod(billingPeriod);
        return pendingRepository.save(action);
    }

    /**
     * Returns only the current user's unexpired-or-awaiting action in this conversation.
     * The UUID is delivered to the authenticated UI as data, not embedded in AI prose.
     */
    @Transactional(readOnly = true)
    public PendingPaymentActionSummary findAwaitingConfirmation(String conversationId, Long societyId) {
        Long userId = currentUserService.getCurrentUserId();
        if (conversationId == null || conversationId.isBlank() || societyId == null || societyId <= 0) {
            return null;
        }

        return pendingRepository.findPendingForConversation(
                        userId, conversationId, societyId, PendingPaymentStatus.AWAITING_CONFIRMATION)
                .stream()
                .findFirst()
                .map(action -> new PendingPaymentActionSummary(
                        action.getId(),
                        action.getApartment().getSociety().getId(),
                        action.getApartment().getSociety().getName(),
                        action.getApartment().getApartmentNumber(),
                        action.getAmount(),
                        action.getDescription(),
                        action.getDueDate(),
                        action.getBillingPeriod(),
                        action.getStatus().name(),
                        action.getExpiresAt()))
                .orElse(null);
    }

    @Transactional(noRollbackFor = PaymentConfirmationExpiredException.class)
    public PaymentResponse confirmPayment(UUID actionId, String conversationId, Long societyId) {
        Long userId = currentUserService.getCurrentUserId();
        PendingPaymentAction action = pendingRepository
                .findForConfirmation(actionId, userId, conversationId, societyId)
                .orElseThrow(() -> new AccessDeniedException(
                        "Pending payment action not found or access denied."));

        if (action.getStatus() != PendingPaymentStatus.AWAITING_CONFIRMATION) {
            throw new IllegalStateException(
                    "This payment action has already been processed or cancelled.");
        }

        if (!action.getExpiresAt().isAfter(LocalDateTime.now())) {
            action.setStatus(PendingPaymentStatus.EXPIRED);
            throw new PaymentConfirmationExpiredException(
                    "Payment confirmation has expired. Please prepare it again.");
        }

        PaymentRequest request = new PaymentRequest(
                action.getApartment().getId(), action.getAmount(),
                action.getDescription(), action.getDueDate(), action.getBillingPeriod());

        PaymentResponse response = paymentService.createPayment(request);
        action.setStatus(PendingPaymentStatus.COMPLETED);
        action.setPaymentId(response.id());
        action.setConfirmedAt(LocalDateTime.now());
        return response;
    }

    private void validatePaymentDetails(
            String conversationId,
            String apartmentNumber,
            Long societyId,
            BigDecimal amount,
            String description,
            LocalDate dueDate,
            String billingPeriod) {

        if (conversationId == null || conversationId.isBlank()) {
            throw new IllegalArgumentException("Conversation ID is required.");
        }
        if (apartmentNumber == null || apartmentNumber.isBlank()) {
            throw new IllegalArgumentException("Apartment number is required.");
        }
        if (societyId == null || societyId <= 0) {
            throw new IllegalArgumentException("A valid society ID is required.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero.");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Payment description is required.");
        }
        if (dueDate == null || dueDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Invalid payment due date.");
        }
        if (billingPeriod == null || !billingPeriod.matches("\\d{4}-(0[1-9]|1[0-2])")) {
            throw new IllegalArgumentException("Invalid billing period. Expected YYYY-MM.");
        }
    }
}
