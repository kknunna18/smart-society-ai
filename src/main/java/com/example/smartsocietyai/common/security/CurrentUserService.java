package com.example.smartsocietyai.common.security;


import com.example.smartsocietyai.auth.reposiotry.UserAccountRepository;
import com.example.smartsocietyai.auth.reposiotry.UserSocietyAccessRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {

    private final UserAccountRepository userRepository;
    private final UserSocietyAccessRepository userSocietyAccessRepository;

    public CurrentUserService(UserAccountRepository userRepository, UserSocietyAccessRepository userSocietyAccessRepository) {
        this.userRepository = userRepository;
        this.userSocietyAccessRepository = userSocietyAccessRepository;
    }

    public Long getCurrentUserId() {

        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalStateException("Authenticated user not found"))
                .getId();
    }

    public String getCurrentUserEmail() {
        return SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();
    }
    public void validateSocietyAccess(Long societyId) {

        Long userId = getCurrentUserId();

        boolean allowed = userSocietyAccessRepository
                .existsByUserIdAndSocietyIdAndActiveTrue(
                        userId, societyId);

        if (!allowed) {
            throw new AccessDeniedException(
                    "You are not authorized to access this society");
        }
    }
}
