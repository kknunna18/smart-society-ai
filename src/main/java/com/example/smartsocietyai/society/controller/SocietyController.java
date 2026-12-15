package com.example.smartsocietyai.society.controller;

import com.example.smartsocietyai.common.security.CurrentUserService;
import com.example.smartsocietyai.payment.service.PaymentService;
import com.example.smartsocietyai.society.dto.*;
import com.example.smartsocietyai.society.service.SocietyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/societies")
@RequiredArgsConstructor
public class SocietyController {

    private final SocietyService societyService;
    private final CurrentUserService currentUserService;
    private final PaymentService paymentService;


    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SocietyResponse createSociety(@Valid @RequestBody SocietyRequest request) {
        return societyService.createSociety(request);
    }

    @GetMapping
    public List<SocietyResponse> getAllSocieties() {
        return societyService.getAllSocieties();
    }

    @GetMapping("/{societyId}")
    public SocietyResponse getSociety(@PathVariable Long societyId) {
        return societyService.getSocietyDetails(societyId);
    }

    @PutMapping
    public ResponseEntity<SocietyResponse> updateSociety(@RequestBody SocietyRequest request) {
        if (request.id() == null) {
            throw new IllegalArgumentException("Society request id cannot be null");
        }
        return ResponseEntity.ok(societyService.updateSociety(request));
    }

    @PostMapping("/search")
    public ResponseEntity<SearchSocietyResponse> search(@RequestBody SearchSocietyRequest request) {
        return ResponseEntity.ok(societyService.searchSociety(request));
    }

    @GetMapping("/{societyId}/delete")
    public ResponseEntity<DeleteSocietyResponse> delete(@PathVariable Long societyId) {
        return ResponseEntity.ok(societyService.deleteBySocietyId(societyId));
    }

    @GetMapping("/my")
    public List<SocietyResponse> getMySocieties() {
        return societyService.getMySocieties();
    }
    @GetMapping("/{societyId}/payments/pending/count")
    public ResponseEntity<Long> getPendingPaymentCount(@PathVariable Long societyId) {

        return ResponseEntity.ok(paymentService.getPendingPaymentCount(societyId));
    }
}
