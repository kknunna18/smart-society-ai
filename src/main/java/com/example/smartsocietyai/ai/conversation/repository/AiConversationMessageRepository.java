package com.example.smartsocietyai.ai.conversation.repository;
import com.example.smartsocietyai.ai.conversation.entity.AiConversationMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface AiConversationMessageRepository extends JpaRepository<AiConversationMessage, Long> {
 List<AiConversationMessage> findByConversationIdOrderByCreatedAtAscIdAsc(Long conversationId);
 void deleteByConversationId(Long conversationId);
}