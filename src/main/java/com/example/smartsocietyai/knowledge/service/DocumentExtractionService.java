package com.example.smartsocietyai.knowledge.service;

import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class DocumentExtractionService {

    private final Tika tika = new Tika();

    public String extractText(MultipartFile file) {

        try {
            String content = tika.parseToString(file.getInputStream());

            if (content == null || content.isBlank()) {
                throw new IllegalArgumentException(
                        "No readable text found in the uploaded document"
                );
            }

            return content.trim();

        } catch (IOException | TikaException ex) {
            throw new IllegalArgumentException(
                    "Unable to extract document content", ex
            );
        }
    }
}
