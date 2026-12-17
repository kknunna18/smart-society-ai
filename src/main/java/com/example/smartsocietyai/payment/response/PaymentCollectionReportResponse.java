package com.example.smartsocietyai.payment.response;

import java.math.BigDecimal;

public record PaymentCollectionReportResponse(
        BigDecimal totalBilled,
        BigDecimal totalCollected,
        BigDecimal outstandingAmount,
        BigDecimal overdueAmount,
        long paymentCount,
        long paidCount,
        long pendingCount,
        long overdueCount,
        BigDecimal collectionRate
) {
}
