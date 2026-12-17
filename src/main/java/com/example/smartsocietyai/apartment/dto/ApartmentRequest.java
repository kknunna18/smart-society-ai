package com.example.smartsocietyai.apartment.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ApartmentRequest(
        @NotBlank String apartmentNumber,
        @NotNull @Min(0) Integer floorNumber
) {
}
