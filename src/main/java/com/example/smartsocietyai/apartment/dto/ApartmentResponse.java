package com.example.smartsocietyai.apartment.dto;

public record ApartmentResponse(
        Long id,
        String apartmentNumber,
        Integer floorNumber,
        Long societyId
) {
}
