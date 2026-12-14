package com.example.smartsocietyai.auth.service;


import com.example.smartsocietyai.ai.audit.repository.AiToolExecutionRepository;
import com.example.smartsocietyai.auth.entity.AiToolExecution;
import com.example.smartsocietyai.common.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AiAuditService {

    private final CurrentUserService currentUserService;
    private final AiToolExecutionRepository auditRepository;

    public AiAuditService(
            CurrentUserService currentUserService,
            AiToolExecutionRepository auditRepository) {

        this.currentUserService = currentUserService;
        this.auditRepository = auditRepository;
    }

    @Transactional
    public void log(
            Long societyId,
            String toolName,
            String request,
            String status) {

        AiToolExecution audit = new AiToolExecution();

        audit.setUserId(currentUserService.getCurrentUserId());
        audit.setSocietyId(societyId);
        audit.setToolName(toolName);
        audit.setRequestSummary(request);
        audit.setExecutionStatus(status);

        auditRepository.save(audit);
    }
}

