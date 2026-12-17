package com.example.smartsocietyai.resident.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ResidentRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @Email String email,
        String phone
) {
}
