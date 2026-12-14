package com.example.smartsocietyai.auth.service;


import com.example.smartsocietyai.ai.audit.repository.AiToolExecutionRepository;
import com.example.smartsocietyai.ai.context.ConversationContext;
import com.example.smartsocietyai.ai.entity.ToolExecutionStatus;
import com.example.smartsocietyai.auth.entity.AiToolExecution;
import com.example.smartsocietyai.common.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiAuditService {

    private final AiToolExecutionRepository auditRepository;
    private final CurrentUserService currentUserService;

    public <T> T execute(String toolName, Supplier<T> operation) {

        Long userId = currentUserService.getCurrentUserId();

        String conversationId = ConversationContext.getOrNull();

        Instant startedAt = Instant.now();

        try {

            T result = operation.get();

            Instant completedAt = Instant.now();

            saveAudit(
                    userId,
                    conversationId,
                    toolName,
                    ToolExecutionStatus.SUCCESS,
                    startedAt,
                    completedAt,
                    null,
                    null
            );

            return result;

        } catch (RuntimeException ex) {

            Instant completedAt = Instant.now();

            saveAudit(
                    userId,
                    conversationId,
                    toolName,
                    ToolExecutionStatus.FAILED,
                    startedAt,
                    completedAt,
                    ex.getClass().getSimpleName(),
                    sanitizeError(ex)
            );

            throw ex;
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveAudit(
            Long userId,
            String conversationId,
            String toolName,
            ToolExecutionStatus status,
            Instant startedAt,
            Instant completedAt,
            String errorType,
            String errorMessage) {

        AiToolExecution audit = new AiToolExecution();

        audit.setUserId(userId);
        audit.setConversationId(conversationId);
        audit.setToolName(toolName);
        audit.setStatus(status);
        audit.setStartedAt(startedAt);
        audit.setCompletedAt(completedAt);

        audit.setDurationMs(
                completedAt.toEpochMilli() - startedAt.toEpochMilli()
        );

        audit.setErrorType(errorType);
        audit.setErrorMessage(errorMessage);
        audit.setCreatedAt(Instant.now());

        auditRepository.save(audit);
    }

    private String sanitizeError(RuntimeException ex) {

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


