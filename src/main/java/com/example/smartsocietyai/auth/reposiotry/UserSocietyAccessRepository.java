package com.example.smartsocietyai.auth.reposiotry;

import com.example.smartsocietyai.auth.entity.UserSocietyAccess;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Query("""
                SELECT usa.society.id
                FROM UserSocietyAccess usa
                WHERE usa.user.id = :userId
                  AND usa.active = true
                  AND usa.society.active = true
            """)
    List<Long> findActiveSocietyIdsByUserId(@Param("userId") Long userId);

    @Query("""
                SELECT CASE WHEN COUNT(usa) > 0 THEN true ELSE false END
                FROM UserSocietyAccess usa
                WHERE usa.user.id = :userId
                  AND usa.society.id = :societyId
                  AND usa.role IN :roles
                  AND usa.active = true
                  AND usa.society.active = true
                  AND usa.user.active = true
            """)
    boolean hasActiveSocietyAccess(
            @Param("userId") Long userId,
            @Param("societyId") Long societyId,
            @Param("roles") List<String> roles
    );
}
