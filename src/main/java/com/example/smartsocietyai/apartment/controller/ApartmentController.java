package com.example.smartsocietyai.apartment.controller;

import com.example.smartsocietyai.apartment.dto.ApartmentRequest;
import com.example.smartsocietyai.apartment.dto.ApartmentResponse;
import com.example.smartsocietyai.apartment.service.ApartmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ApartmentController {

    private final ApartmentService apartmentService;

    public ApartmentController(ApartmentService apartmentService) {
        this.apartmentService = apartmentService;
    }

    @PostMapping("/societies/{societyId}/apartments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApartmentResponse createApartment(
            @PathVariable Long societyId,
            @Valid @RequestBody ApartmentRequest request) {
        return apartmentService.createApartment(societyId, request);
    }

    @GetMapping("/societies/{societyId}/apartments")
    public List<ApartmentResponse> getApartments(@PathVariable Long societyId) {
        return apartmentService.getApartments(societyId);
    }
}
