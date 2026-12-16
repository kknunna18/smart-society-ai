package com.example.smartsocietyai.resident.dto;

public record ResidentResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        Long apartmentId
) {
}
