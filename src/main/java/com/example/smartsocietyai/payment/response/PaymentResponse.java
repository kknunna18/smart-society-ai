package com.example.smartsocietyai.payment.response;

import com.example.smartsocietyai.payment.util.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record PaymentResponse(
        Long id,
        Long apartmentId,
        String apartmentNumber,
        String societyName,
        BigDecimal amount,
        String description,
        PaymentStatus status,
        LocalDate dueDate,
        LocalDateTime paidAt,
        LocalDateTime createdAt,
        String billingPeriod
) {
}
