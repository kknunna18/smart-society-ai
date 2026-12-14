package com.example.smartsocietyai.payment.controller;


import com.example.smartsocietyai.payment.response.PaymentResponse;
import com.example.smartsocietyai.payment.service.PendingPaymentService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/ai/conversations")
@RequiredArgsConstructor
public class PaymentConfirmationController {

    private final PendingPaymentService pendingPaymentService;

    @PostMapping("/{conversationId}/payments/{actionId}/confirm")
    public PaymentResponse confirmPayment(
            @PathVariable String conversationId,
            @PathVariable UUID actionId) {

        return pendingPaymentService.confirmPayment(
                actionId,
                conversationId
        );
    }
}
