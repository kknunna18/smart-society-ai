package com.example.smartsocietyai.ai.conversation.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "ai_conversation_messages", indexes = {
    @Index(name = "idx_ai_message_conversation_created", columnList = "conversation_id,created_at")
})
@Getter
@Setter
@NoArgsConstructor
public class AiConversationMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false)
    private AiConversation conversation;

    @Column(nullable = false, length = 12)
    private String role;

    // Portable large-text mapping: CLOB on Oracle and the dialect-specific
    // large-text representation on PostgreSQL.
    @Lob
    @Column(nullable = false)
    private String content;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() { createdAt = LocalDateTime.now(); }
}
