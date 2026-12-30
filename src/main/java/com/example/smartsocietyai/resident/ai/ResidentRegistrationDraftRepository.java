package com.example.smartsocietyai.resident.ai;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ResidentRegistrationDraftRepository
        extends JpaRepository<ResidentRegistrationDraftEntity, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select draft
            from ResidentRegistrationDraftEntity draft
            where draft.id = :id
              and draft.userId = :userId
              and draft.societyId = :societyId
            """)
    Optional<ResidentRegistrationDraftEntity> findForConfirmation(
            @Param("id") String id,
            @Param("userId") Long userId,
            @Param("societyId") Long societyId);
}
