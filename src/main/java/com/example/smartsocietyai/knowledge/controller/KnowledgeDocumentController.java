package com.example.smartsocietyai.knowledge.controller;

import com.example.smartsocietyai.knowledge.dto.DocumentUploadResponse;
import com.example.smartsocietyai.knowledge.service.DocumentIngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/knowledge/documents")
@RequiredArgsConstructor
public class KnowledgeDocumentController {

    private final DocumentIngestionService ingestionService;

    @PostMapping(
            value = "/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<DocumentUploadResponse> uploadDocument(
            @RequestParam Long societyId,
            @RequestParam("file") MultipartFile file) {

        DocumentUploadResponse response =
                ingestionService.uploadDocument(societyId, file);

        return ResponseEntity.ok(response);
    }
}
