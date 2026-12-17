package com.example.smartsocietyai.ai.conversation.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "ai_conversations",
    uniqueConstraints = @UniqueConstraint(name = "uk_ai_conversation_owner_scope_public_id",
        columnNames = {"user_id", "society_id", "public_id"}),
    indexes = @Index(name = "idx_ai_conversation_owner_scope_updated",
        columnList = "user_id,society_id,updated_at"))
@Getter
@Setter
@NoArgsConstructor
public class AiConversation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, length = 100)
    private String publicId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "society_id", nullable = false)
    private Long societyId;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(); }
}
