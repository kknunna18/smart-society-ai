package com.example.smartsocietyai.ai.audit.repository;


import com.example.smartsocietyai.auth.entity.AiToolExecution;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AiToolExecutionRepository
        extends JpaRepository<AiToolExecution, Long> {

    List<AiToolExecution> findByUserIdOrderByCreatedAtDesc(
            Long userId);

    List<AiToolExecution> findBySocietyIdOrderByCreatedAtDesc(
            Long societyId);

    List<AiToolExecution> findByUserIdAndSocietyIdOrderByCreatedAtDesc(
            Long userId,
            Long societyId);
}
