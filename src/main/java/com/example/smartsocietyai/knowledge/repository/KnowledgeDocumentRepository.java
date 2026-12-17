
package com.example.smartsocietyai.knowledge.repository;

import com.example.smartsocietyai.knowledge.entity.DocumentStatus;
import com.example.smartsocietyai.knowledge.entity.KnowledgeDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface KnowledgeDocumentRepository
        extends JpaRepository<KnowledgeDocument, Long> {

    List<KnowledgeDocument> findBySociety_Id(Long societyId);

    boolean existsBySociety_IdAndDocumentName(
            Long societyId,
            String documentName
    );

    List<KnowledgeDocument> findByIdInAndSociety_IdAndStatus(
            Collection<Long> documentIds,
            Long societyId,
            DocumentStatus status
    );
}

