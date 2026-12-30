package com.example.smartsocietyai.resident.ai;

import com.example.smartsocietyai.auth.reposiotry.UserAccountRepository;
import com.example.smartsocietyai.common.security.CurrentUserService;
import com.example.smartsocietyai.resident.dto.ResidentRequest;
import com.example.smartsocietyai.resident.dto.ResidentResponse;
import com.example.smartsocietyai.resident.service.ResidentService;
import com.example.smartsocietyai.apartment.repository.ApartmentRepository;
import com.example.smartsocietyai.apartment.entity.Apartment;
import com.example.smartsocietyai.society.service.SocietyAuthorizationService;
import com.example.smartsocietyai.society.util.SocietyRoles;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/ai/resident-registrations")
@RequiredArgsConstructor
public class ResidentRegistrationController {
    private final ApartmentRepository apartments;
    private final ResidentService residents;
    private final SocietyAuthorizationService authorization;
    private final CurrentUserService currentUser;
    private final UserAccountRepository accounts;

    private static final ConcurrentHashMap<String, Entry> DRAFTS = new ConcurrentHashMap<>();
    private static final long TTL = 10 * 60 * 1000L;

    @PostMapping("/draft")
    @ResponseStatus(HttpStatus.CREATED)
    public DraftResponse prepare(@Valid @RequestBody DraftRequest request) {
        Long userId = currentUser.getCurrentUserId();
        Long societyId = request.societyId();

        // The society ID is supplied from the authenticated chat's selected scope.
        // Never rely on an LLM-provided value without checking the user's access.
        authorization.validateSocietyAccess(userId, societyId, SocietyRoles.MANAGEMENT);

        String email = request.accountEmail().trim().toLowerCase(Locale.ROOT);
        if (accounts.findByEmail(email).isEmpty()) {
            throw new IllegalArgumentException("No existing application account matches this email.");
        }

        Apartment apartment = apartments.findAccessibleApartment(
                        userId, request.apartmentNumber().trim(), societyId)
                .orElseThrow(() -> new IllegalArgumentException("Apartment not found in the selected society."));

        String reference = UUID.randomUUID().toString();
        DRAFTS.put(reference, new Entry(new Draft(
                request.firstName().trim(), request.lastName().trim(), email,
                request.phone(), apartment.getId(), societyId, userId), System.currentTimeMillis()));

        return new DraftResponse(reference, request.firstName().trim(), request.lastName().trim(),
                apartment.getApartmentNumber(), email, request.phone(), "AWAITING_CONFIRMATION");
    }

    @PostMapping("/{registrationId}/confirm")
    public ResidentResponse confirm(@PathVariable String registrationId) {
        Entry entry = DRAFTS.get(registrationId);
        if (entry == null || System.currentTimeMillis() - entry.createdAt() > TTL) {
            DRAFTS.remove(registrationId);
            throw new IllegalArgumentException("Registration draft expired. Please start again.");
        }

        Draft draft = entry.draft();
        Long userId = currentUser.getCurrentUserId();
        if (!draft.userId().equals(userId)) {
            throw new AccessDeniedException("Registration draft does not belong to the authenticated user.");
        }

        authorization.validateSocietyAccess(userId, draft.societyId(), SocietyRoles.MANAGEMENT);

        // Remove only after ownership and authorization checks, so another user cannot invalidate a draft.
        if (!DRAFTS.remove(registrationId, entry)) {
            throw new IllegalArgumentException("Registration draft was already confirmed or expired.");
        }

        return residents.createResident(draft.apartmentId(),
                new ResidentRequest(draft.firstName(), draft.lastName(), draft.email(), draft.phone()));
    }

    public record DraftRequest(
            @NotNull @Positive Long societyId,
            @NotBlank @Size(max = 80) String firstName,
            @NotBlank @Size(max = 80) String lastName,
            @NotBlank @Email String accountEmail,
            @Size(max = 30) String phone,
            @NotBlank @Size(max = 30) String apartmentNumber) {
    }

    public record DraftResponse(String registrationId, String firstName, String lastName,
                                String apartmentNumber, String accountEmail, String phone, String status) {
    }

    private record Draft(String firstName, String lastName, String email, String phone,
                         Long apartmentId, Long societyId, Long userId) {
    }

    private record Entry(Draft draft, long createdAt) {
    }
}
