package com.example.smartsocietyai.auth.reposiotry;

import com.example.smartsocietyai.auth.entity.UserSocietyAccess;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserSocietyAccessRepository
        extends JpaRepository<UserSocietyAccess, Long> {

    boolean existsByUserIdAndSocietyIdAndActiveTrue(
            Long userId,
            Long societyId
    );
    boolean existsByUser_IdAndSociety_IdAndRoleInAndActiveTrue(
            Long userId,
            Long societyId,
            List<String> roles
    );
}
