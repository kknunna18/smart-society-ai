package com.example.smartsocietyai.ai.service;



import com.example.smartsocietyai.ai.audit.repository.AiToolExecutionRepository;

import com.example.smartsocietyai.ai.entity.ToolExecutionStatus;

import com.example.smartsocietyai.auth.entity.AiToolExecution;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AiToolAuditWriter {

    private final AiToolExecutionRepository repository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(
            Long userId,
            String conversationId,
            String toolName,
            ToolExecutionStatus status,
            Instant startedAt,
            Instant completedAt,
            long durationMs,
            String errorType,
            String errorMessage) {

        AiToolExecution execution = new AiToolExecution();

        execution.setUserId(userId);
        execution.setConversationId(conversationId);
        execution.setToolName(toolName);
        execution.setStatus(status);
        execution.setStartedAt(startedAt);
        execution.setCompletedAt(completedAt);
        execution.setDurationMs(durationMs);
        execution.setErrorType(errorType);
        execution.setErrorMessage(errorMessage);
        execution.setCreatedAt(Instant.now());

        repository.save(execution);
    }
}
