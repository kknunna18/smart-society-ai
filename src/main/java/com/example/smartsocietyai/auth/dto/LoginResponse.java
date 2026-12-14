package com.example.smartsocietyai.auth.dto;

public record LoginResponse(
        String accessToken,
        String tokenType,
        Long userId,
        String fullName,
        String email
) {
}
