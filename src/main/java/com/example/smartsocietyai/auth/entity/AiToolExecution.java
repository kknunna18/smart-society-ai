package com.example.smartsocietyai.auth.entity;

import com.example.smartsocietyai.ai.entity.ToolExecutionStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;


@Entity
@Table(name = "ai_tool_execution")
@Getter
@Setter
public class AiToolExecution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "conversation_id", length = 100)
    private String conversationId;

    @Column(name = "tool_name", nullable = false, length = 150)
    private String toolName;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private ToolExecutionStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "error_type")
    private String errorType;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
