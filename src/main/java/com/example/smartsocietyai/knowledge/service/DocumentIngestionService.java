package com.example.smartsocietyai.knowledge.service;

import com.example.smartsocietyai.common.security.CurrentUserService;
import com.example.smartsocietyai.knowledge.dto.DocumentUploadResponse;
import com.example.smartsocietyai.knowledge.entity.DocumentStatus;
import com.example.smartsocietyai.knowledge.entity.KnowledgeDocument;
import com.example.smartsocietyai.knowledge.repository.KnowledgeDocumentRepository;
import com.example.smartsocietyai.society.entity.Society;
import com.example.smartsocietyai.society.service.SocietyAuthorizationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentIngestionService {

    private static final List<String> DOCUMENT_UPLOAD_ROLES =
            List.of("ADMIN", "MANAGER");

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    private static final List<String> ALLOWED_EXTENSIONS =
            List.of(".pdf", ".docx", ".txt");

    private final CurrentUserService currentUserService;
    private final SocietyAuthorizationService authorizationService;
    private final KnowledgeDocumentRepository documentRepository;
    private final DocumentExtractionService extractionService;
    private final VectorStore vectorStore;

    private final TokenTextSplitter textSplitter =
            TokenTextSplitter.builder()
                    .withChunkSize(800)
                    .withMinChunkSizeChars(350)
                    .withMinChunkLengthToEmbed(5)
                    .withMaxNumChunks(10000)
                    .withKeepSeparator(true)
                    .build();

    public DocumentUploadResponse uploadDocument(
            Long societyId,
            MultipartFile file) {

        Long userId = currentUserService.getCurrentUserId();

        // 1. Validate society authorization
        authorizationService.validateSocietyAccess(
                userId,
                societyId,
                DOCUMENT_UPLOAD_ROLES
        );

        // 2. Validate uploaded file
        validateFile(file);

        // 3. Extract document text
        String extractedText = extractionService.extractText(file);

        if (extractedText == null || extractedText.isBlank()) {
            throw new IllegalArgumentException(
                    "The uploaded document contains no readable text."
            );
        }

        // 4. Save document metadata
        KnowledgeDocument document = new KnowledgeDocument();

        Society society = new Society();
        society.setId(societyId);

        document.setSociety(society);
        document.setDocumentName(file.getOriginalFilename());
        document.setContentType(file.getContentType());
        document.setFileSize(file.getSize());
        document.setUploadedBy(userId);
        document.setStatus(DocumentStatus.PROCESSING);
        document.setTotalChunks(0);

        KnowledgeDocument savedDocument =
                documentRepository.save(document);

        try {

            // 5. Create original Spring AI document
            Map<String, Object> metadata = new HashMap<>();

            metadata.put("societyId", societyId.toString());
            metadata.put("documentId", savedDocument.getId().toString());
            metadata.put("documentName", savedDocument.getDocumentName());
            metadata.put("uploadedBy", userId.toString());

            Document originalDocument =
                    new Document(extractedText, metadata);

            // 6. Split document into chunks
            List<Document> splitDocuments =
                    textSplitter.apply(List.of(originalDocument));

            if (splitDocuments.isEmpty()) {
                throw new IllegalStateException(
                        "No valid text chunks generated from document."
                );
            }

            // 7. Add chunk metadata
            List<Document> chunks = new ArrayList<>();

            for (int i = 0; i < splitDocuments.size(); i++) {

                Document chunk = splitDocuments.get(i);

                Map<String, Object> chunkMetadata =
                        new HashMap<>(chunk.getMetadata());

                chunkMetadata.put("chunkNumber", i + 1);

                Document enrichedChunk =
                        new Document(
                                chunk.getText(),
                                chunkMetadata
                        );

                chunks.add(enrichedChunk);
            }

            // 8. Generate embeddings and save to PGVector
            vectorStore.add(chunks);

            // 9. Update document status
            savedDocument.setTotalChunks(chunks.size());
            savedDocument.setStatus(DocumentStatus.COMPLETED);

            documentRepository.save(savedDocument);

            log.info(
                    "Document ingestion completed. DocumentId: {}, Chunks: {}",
                    savedDocument.getId(),
                    chunks.size()
            );

            return new DocumentUploadResponse(
                    savedDocument.getId(),
                    savedDocument.getDocumentName(),
                    savedDocument.getStatus().name(),
                    "Document uploaded, processed and indexed successfully."
            );

        } catch (RuntimeException ex) {

            savedDocument.setStatus(DocumentStatus.FAILED);
            documentRepository.save(savedDocument);

            log.error(
                    "Document ingestion failed. DocumentId: {}",
                    savedDocument.getId(),
                    ex
            );

            throw new IllegalStateException(
                    "Document uploaded but embedding generation or vector storage failed.",
                    ex
            );
        }
    }

    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please select a document to upload."
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Maximum document size allowed is 10 MB."
            );
        }

        String filename = file.getOriginalFilename();

        if (filename == null || filename.isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid document filename."
            );
        }

        String normalizedName = filename.toLowerCase();

        boolean allowed = ALLOWED_EXTENSIONS.stream()
                .anyMatch(normalizedName::endsWith);

        if (!allowed) {
            throw new IllegalArgumentException(
                    "Only PDF, DOCX and TXT files are supported."
            );
        }
    }
}
