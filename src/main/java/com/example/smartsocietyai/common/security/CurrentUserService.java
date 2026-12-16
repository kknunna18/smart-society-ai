package com.example.smartsocietyai.common.security;

import com.example.smartsocietyai.auth.reposiotry.UserAccountRepository;
import com.example.smartsocietyai.auth.reposiotry.UserSocietyAccessRepository;
import com.example.smartsocietyai.society.util.SocietyRoles;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {

    private final UserAccountRepository userRepository;
    private final UserSocietyAccessRepository userSocietyAccessRepository;

    public CurrentUserService(
            UserAccountRepository userRepository,
            UserSocietyAccessRepository userSocietyAccessRepository) {
        this.userRepository = userRepository;
        this.userSocietyAccessRepository = userSocietyAccessRepository;
    }

    public Long getCurrentUserId() {
        String email = getCurrentUserEmail();
        return userRepository.findByEmail(email)
                .filter(user -> Boolean.TRUE.equals(user.getActive()))
                .orElseThrow(() -> new AccessDeniedException("Authenticated user is inactive or unavailable."))
                .getId();
    }

    public String getCurrentUserEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getName() == null
                || "anonymousUser".equals(authentication.getName())) {
            throw new AccessDeniedException("Authentication is required.");
        }
        return authentication.getName();
    }

    public void validateSocietyAccess(Long societyId) {
        Long userId = getCurrentUserId();
        boolean allowed = userSocietyAccessRepository
                .hasActiveSocietyAccess(userId, societyId, SocietyRoles.ALL_MEMBERS);
        if (!allowed) {
            throw new AccessDeniedException("You are not authorized to access this society.");
        }
    }
}
