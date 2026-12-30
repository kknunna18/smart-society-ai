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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/ai/resident-registrations")
@RequiredArgsConstructor
public class ResidentRegistrationController {

    private static final long DRAFT_TTL_HOURS = 24;

    private final ApartmentRepository apartments;
    private final ResidentService residents;
    private final SocietyAuthorizationService authorization;
    private final CurrentUserService currentUser;
    private final UserAccountRepository accounts;
    private final ResidentRegistrationDraftRepository drafts;

    @PostMapping("/draft")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public DraftResponse prepare(@Valid @RequestBody DraftRequest request) {
        Long userId = currentUser.getCurrentUserId();
        Long societyId = request.societyId();
        authorization.validateSocietyAccess(userId, societyId, SocietyRoles.MANAGEMENT);

        String email = request.accountEmail().trim().toLowerCase(Locale.ROOT);
        if (accounts.findByEmail(email).isEmpty()) {
            throw new IllegalArgumentException("No existing application account matches this email.");
        }

        Apartment apartment = apartments.findAccessibleApartment(
                        userId, request.apartmentNumber().trim(), societyId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Apartment not found in the selected society."));

        LocalDateTime now = LocalDateTime.now();
        ResidentRegistrationDraftEntity draft = new ResidentRegistrationDraftEntity();
        draft.setId(UUID.randomUUID().toString());
        draft.setUserId(userId);
        draft.setSocietyId(societyId);
        draft.setApartmentId(apartment.getId());
        draft.setFirstName(request.firstName().trim());
        draft.setLastName(request.lastName().trim());
        draft.setAccountEmail(email);
        draft.setPhone(request.phone() == null || request.phone().isBlank()
                ? null : request.phone().trim());
        draft.setCreatedAt(now);
        draft.setExpiresAt(now.plusHours(DRAFT_TTL_HOURS));
        drafts.save(draft);

        return new DraftResponse(draft.getId(), draft.getFirstName(), draft.getLastName(),
                apartment.getApartmentNumber(), draft.getAccountEmail(), draft.getPhone(),
                "AWAITING_CONFIRMATION", draft.getExpiresAt());
    }

    @PostMapping("/{registrationId}/confirm")
    @Transactional
    public ResidentResponse confirm(@PathVariable String registrationId) {
        Long userId = currentUser.getCurrentUserId();

        // Lock and scope the draft to the authenticated user. The society ID is read
        // from the persisted draft and authorization is checked again before creation.
        ResidentRegistrationDraftEntity draft = drafts.findAll().stream()
                .filter(item -> item.getId().equals(registrationId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Registration draft was not found. Please prepare a new registration."));

        if (!draft.getUserId().equals(userId)) {
            throw new AccessDeniedException("Registration draft does not belong to the authenticated user.");
        }

        ResidentRegistrationDraftEntity lockedDraft = drafts.findForConfirmation(
                        registrationId, userId, draft.getSocietyId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Registration draft was already completed or is unavailable."));

        if (lockedDraft.getExpiresAt().isBefore(LocalDateTime.now())) {
            drafts.delete(lockedDraft);
            throw new IllegalArgumentException(
                    "Registration draft expired. Please prepare a new registration.");
        }

        authorization.validateSocietyAccess(userId, lockedDraft.getSocietyId(), SocietyRoles.MANAGEMENT);

        ResidentResponse response = residents.createResident(lockedDraft.getApartmentId(),
                new ResidentRequest(lockedDraft.getFirstName(), lockedDraft.getLastName(),
                        lockedDraft.getAccountEmail(), lockedDraft.getPhone()));

        drafts.delete(lockedDraft);
        return response;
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
                                String apartmentNumber, String accountEmail, String phone,
                                String status, LocalDateTime expiresAt) {
    }
}
