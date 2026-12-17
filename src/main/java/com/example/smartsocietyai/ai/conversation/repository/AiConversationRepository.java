package com.example.smartsocietyai.ai.conversation.repository;

import com.example.smartsocietyai.ai.conversation.entity.AiConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AiConversationRepository extends JpaRepository<AiConversation, Long> {
    List<AiConversation> findTop10ByUserIdAndSocietyIdOrderByUpdatedAtDesc(Long userId, Long societyId);
    Optional<AiConversation> findByPublicIdAndUserIdAndSocietyId(String publicId, Long userId, Long societyId);
    void deleteByUserIdAndSocietyIdAndIdNotIn(Long userId, Long societyId, List<Long> retainedIds);
}