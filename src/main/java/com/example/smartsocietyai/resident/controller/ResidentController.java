package com.example.smartsocietyai.resident.controller;

import com.example.smartsocietyai.resident.dto.*;
import com.example.smartsocietyai.resident.service.ResidentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ResidentController {

    private final ResidentService residentService;

    public ResidentController(ResidentService residentService) {
        this.residentService = residentService;
    }

    @PostMapping("/apartments/{apartmentId}/residents")
    @ResponseStatus(HttpStatus.CREATED)
    public ResidentResponse createResident(@PathVariable Long apartmentId,
                                           @Valid @RequestBody ResidentRequest request) {
        return residentService.createResident(apartmentId, request);
    }

    @GetMapping("/apartments/{apartmentId}/residents")
    public List<ResidentResponse> getResidents(@PathVariable Long apartmentId) {
        return residentService.getResidents(apartmentId);
    }

    @DeleteMapping("/residents/{residentId}")
    public ResponseEntity<DeleteResidentResponse> deleteResident(@PathVariable Long residentId) {
        return ResponseEntity.ok(residentService.deleteByResidentId(residentId));
    }

    @PutMapping("/residents/{residentId}")
    public ResponseEntity<ResidentResponse> updateResident(
            @PathVariable Long residentId,
            @Valid @RequestBody ResidentRequest residentRequest) {
        return ResponseEntity.ok(residentService.updateResident(residentId, residentRequest));
    }

    @GetMapping("/residents/{id}")
    public ResponseEntity<ResidentResponse> getResident(@PathVariable Long id) {
        return ResponseEntity.ok(residentService.getResidentDetails(id));
    }

    @PostMapping("/residents/search")
    public ResponseEntity<SearchResidentResponse> searchResident(
            @Valid @RequestBody SearchResidentRequest request) {
        return ResponseEntity.ok(residentService.searchResidents(request));
    }

    @GetMapping("/societies/{societyId}/residents/count")
    public ResponseEntity<Long> getResidentCount(@PathVariable Long societyId) {
        return ResponseEntity.ok(residentService.countResidentsBySocietyId(societyId));
    }
}
