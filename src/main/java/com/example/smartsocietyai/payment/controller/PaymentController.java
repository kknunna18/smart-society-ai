package com.example.smartsocietyai.payment.controller;

import com.example.smartsocietyai.payment.request.PaymentRequest;
import com.example.smartsocietyai.payment.response.PaymentResponse;
import com.example.smartsocietyai.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // Create payment
    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @Valid @RequestBody PaymentRequest request) {

        return ResponseEntity.ok(
                paymentService.createPayment(request));
    }

    // Get payments for a resident
    @GetMapping("/apartment/{apartmentId}")
    public ResponseEntity<Page<PaymentResponse>> getPayments(
            @PathVariable Long apartmentId,
            @PageableDefault(size = 10, sort = "dueDate")
            Pageable pageable) {

        return ResponseEntity.ok(
                paymentService.getPayments(apartmentId, pageable));
    }

    // Mark payment as paid
    @PatchMapping("/{paymentId}/pay")
    public ResponseEntity<PaymentResponse> markAsPaid(
            @PathVariable Long paymentId) {

        return ResponseEntity.ok(
                paymentService.markAsPaid(paymentId));
    }


}
