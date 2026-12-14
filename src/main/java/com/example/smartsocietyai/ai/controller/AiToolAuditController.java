package com.example.smartsocietyai.ai.controller;

import com.example.smartsocietyai.ai.audit.repository.AiToolExecutionRepository;
import com.example.smartsocietyai.auth.entity.AiToolExecution;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/ai-audit")
@RequiredArgsConstructor
public class AiToolAuditController {

    private final AiToolExecutionRepository repository;

    @GetMapping
    public Page<AiToolExecution> getAuditHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return repository.findAll(pageable);
    }
}
