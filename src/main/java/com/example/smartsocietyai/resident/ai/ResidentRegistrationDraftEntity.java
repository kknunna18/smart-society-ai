package com.example.smartsocietyai.resident.ai;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "ai_resident_registration_drafts",
        indexes = @Index(name = "idx_ai_resident_draft_owner_scope",
                columnList = "user_id,society_id,expires_at"))
@Getter
@Setter
@NoArgsConstructor
public class ResidentRegistrationDraftEntity {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "society_id", nullable = false)
    private Long societyId;

    @Column(name = "apartment_id", nullable = false)
    private Long apartmentId;

    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    @Column(name = "account_email", nullable = false, length = 254)
    private String accountEmail;

    @Column(length = 30)
    private String phone;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;
}
