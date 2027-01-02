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

    @Column(name = "voice_input_tokens", nullable = false, columnDefinition = "bigint default 0")
    private long voiceInputTokens;

    @Column(name = "voice_output_tokens", nullable = false, columnDefinition = "bigint default 0")
    private long voiceOutputTokens;

    @Column(name = "voice_estimated_cost_usd", nullable = false, precision = 14, scale = 8, columnDefinition = "decimal(14,8) default 0")
    private java.math.BigDecimal voiceEstimatedCostUsd = java.math.BigDecimal.ZERO;

    @Column(name = "voice_duration_seconds", nullable = false, columnDefinition = "bigint default 0")
    private long voiceDurationSeconds;

    @Column(name = "voice_model", length = 100)
    private String voiceModel;

    @Column(name = "voice_session_expires_at")
    private LocalDateTime voiceSessionExpiresAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(); }
}
