package com.example.smartsocietyai.ai.service;

import com.example.smartsocietyai.ai.context.ConversationContext;
import com.example.smartsocietyai.ai.entity.ToolExecutionStatus;
import com.example.smartsocietyai.common.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class AiToolAuditService {

    private final AiToolAuditWriter auditWriter;
    private final CurrentUserService currentUserService;

    public <T> T execute(String toolName, Supplier<T> operation) {

        Long userId = currentUserService.getCurrentUserId();

        String conversationId =
                ConversationContext.getOrNull();

        Instant startedAt = Instant.now();

        try {

            T result = operation.get();

            Instant completedAt = Instant.now();

            auditWriter.record(
                    userId,
                    conversationId,
                    toolName,
                    ToolExecutionStatus.SUCCESS,
                    startedAt,
                    completedAt,
                    completedAt.toEpochMilli()
                            - startedAt.toEpochMilli(),
                    null,
                    null
            );

            return result;

        } catch (RuntimeException ex) {

            Instant completedAt = Instant.now();

            auditWriter.record(
                    userId,
                    conversationId,
                    toolName,
                    ToolExecutionStatus.FAILED,
                    startedAt,
                    completedAt,
                    completedAt.toEpochMilli()
                            - startedAt.toEpochMilli(),
                    ex.getClass().getSimpleName(),
                    safeErrorMessage(ex)
            );

            throw ex;
        }
    }

    private String safeErrorMessage(RuntimeException ex) {

        // Avoid storing potentially sensitive exception details.
        String message = ex.getMessage();

        if (message == null || message.isBlank()) {
            return "Tool execution failed";
        }

        message = message.replaceAll("[\\r\\n\\t]", " ");

        return message.length() > 1000
                ? message.substring(0, 1000)
                : message;
    }
}
