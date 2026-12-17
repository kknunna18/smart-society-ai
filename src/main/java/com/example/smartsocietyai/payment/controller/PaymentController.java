package com.example.smartsocietyai.payment.controller;

import com.example.smartsocietyai.payment.request.PaymentRequest;
import com.example.smartsocietyai.payment.response.PaymentCollectionReportResponse;
import com.example.smartsocietyai.payment.response.PaymentResponse;
import com.example.smartsocietyai.payment.service.PaymentService;
import com.example.smartsocietyai.payment.util.PaymentStatus;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.ok(paymentService.createPayment(request));
    }

    @GetMapping("/apartment/{apartmentId}")
    public ResponseEntity<Page<PaymentResponse>> getPayments(
            @PathVariable Long apartmentId,
            @PageableDefault(size = 10, sort = "dueDate") Pageable pageable) {
        return ResponseEntity.ok(paymentService.getPayments(apartmentId, pageable));
    }

    @GetMapping("/society/{societyId}")
    public ResponseEntity<Page<PaymentResponse>> getSocietyPayments(
            @PathVariable Long societyId,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) Long apartmentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "dueDate") Pageable pageable) {
        return ResponseEntity.ok(paymentService.getSocietyPayments(
                societyId, status, apartmentId, fromDate, toDate, search, pageable));
    }

    @GetMapping("/society/{societyId}/report")
    public ResponseEntity<PaymentCollectionReportResponse> getSocietyPaymentReport(
            @PathVariable Long societyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok(
                paymentService.getSocietyPaymentReport(societyId, fromDate, toDate));
    }

    @PatchMapping("/{paymentId}/pay")
    public ResponseEntity<PaymentResponse> markAsPaid(@PathVariable Long paymentId) {
        return ResponseEntity.ok(paymentService.markAsPaid(paymentId));
    }
}
