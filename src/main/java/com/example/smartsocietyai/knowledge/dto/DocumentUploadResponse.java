package com.example.smartsocietyai.knowledge.dto;

public record DocumentUploadResponse(
        Long documentId,
        String documentName,
        String status,
        String message
) {
}