package com.example.smartsocietyai.society.service;

import com.example.smartsocietyai.auth.reposiotry.UserSocietyAccessRepository;
import com.example.smartsocietyai.society.util.SocietyRoles;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SocietyAuthorizationService {

    private final UserSocietyAccessRepository accessRepository;

    public void validatePaymentCreationAccess(Long userId, Long societyId) {
        validateSocietyAccess(userId, societyId, SocietyRoles.MANAGEMENT);
    }

    public void validateSocietyAccess(
            Long userId,
            Long societyId,
            List<String> allowedRoles) {

        if (userId == null || societyId == null || societyId <= 0
                || allowedRoles == null || allowedRoles.isEmpty()) {
            throw new AccessDeniedException("Invalid user, society or role information.");
        }

        if (!hasSocietyAccess(userId, societyId, allowedRoles)) {
            throw new AccessDeniedException("You do not have access to this active society.");
        }
    }

    public boolean hasSocietyAccess(
            Long userId,
            Long societyId,
            List<String> allowedRoles) {

        if (userId == null || societyId == null || societyId <= 0
                || allowedRoles == null || allowedRoles.isEmpty()) {
            return false;
        }

        return accessRepository.hasActiveSocietyAccess(userId, societyId, allowedRoles);
    }
}
