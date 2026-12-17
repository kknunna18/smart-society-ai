package com.example.smartsocietyai.payment.controller;


import com.example.smartsocietyai.payment.response.PaymentResponse;
import com.example.smartsocietyai.payment.service.PendingPaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/ai/conversations")
@RequiredArgsConstructor
public class PaymentConfirmationController {

    private final PendingPaymentService pendingPaymentService;

    @PostMapping("/{conversationId}/payments/{actionId}/confirm")
    public PaymentResponse confirmPayment(
            @PathVariable String conversationId,
            @PathVariable UUID actionId,
            @RequestParam Long societyId) {

        return pendingPaymentService.confirmPayment(
                actionId,
                conversationId,
                societyId
        );
    }
}
