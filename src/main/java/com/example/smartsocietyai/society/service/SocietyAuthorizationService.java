package com.example.smartsocietyai.society.service;


import com.example.smartsocietyai.auth.reposiotry.UserSocietyAccessRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SocietyAuthorizationService {

    private final UserSocietyAccessRepository accessRepository;

    private static final List<String> PAYMENT_CREATION_ROLES =
            List.of("ADMIN", "MANAGER");

    /**
     * Validate whether the authenticated user can create
     * maintenance payments for the specified society.
     */
    @Transactional(readOnly = true)
    public void validatePaymentCreationAccess(
            Long userId,
            Long societyId) {

        if (userId == null || societyId == null) {
            throw new AccessDeniedException(
                    "User or society information is missing."
            );
        }

        boolean hasAccess =
                accessRepository
                        .existsByUser_IdAndSociety_IdAndRoleInAndActiveTrue(
                                userId,
                                societyId,
                                PAYMENT_CREATION_ROLES
                        );

        if (!hasAccess) {
            throw new AccessDeniedException(
                    "You do not have permission to create payments "
                            + "for this society."
            );
        }
    }

    /**
     * Validate whether the authenticated user can access
     * a particular society with the specified roles.
     */
    @Transactional(readOnly = true)
    public void validateSocietyAccess(
            Long userId,
            Long societyId,
            List<String> allowedRoles) {

        if (userId == null || societyId == null ||
                allowedRoles == null || allowedRoles.isEmpty()) {
            throw new AccessDeniedException(
                    "Invalid user, society or role information."
            );
        }

        boolean hasAccess =
                accessRepository
                        .existsByUser_IdAndSociety_IdAndRoleInAndActiveTrue(
                                userId,
                                societyId,
                                allowedRoles
                        );

        if (!hasAccess) {
            throw new AccessDeniedException(
                    "You do not have access to this society."
            );
        }
    }
}
