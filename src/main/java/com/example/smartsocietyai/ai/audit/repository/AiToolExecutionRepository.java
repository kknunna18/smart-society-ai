package com.example.smartsocietyai.ai.audit.repository;


import com.example.smartsocietyai.auth.entity.AiToolExecution;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiToolExecutionRepository
        extends JpaRepository<AiToolExecution, Long> {
}