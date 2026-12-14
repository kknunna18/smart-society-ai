package com.example.smartsocietyai.society.repository;

import com.example.smartsocietyai.society.entity.Society;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SocietyRepository extends JpaRepository<Society, Long> {
    Optional<Society> findByCode(String code);
}
