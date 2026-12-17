package com.example.smartsocietyai.ai.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/** Safe, structured details for the authenticated UI confirmation card. */
public record PendingPaymentActionSummary(
        UUID actionId,
        Long societyId,
        String societyName,
        String apartmentNumber,
        BigDecimal amount,
        String description,
        LocalDate dueDate,
        String billingPeriod,
        String status,
        LocalDateTime expiresAt
) {
}
