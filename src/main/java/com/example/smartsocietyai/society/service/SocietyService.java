package com.example.smartsocietyai.society.service;

import com.example.smartsocietyai.apartment.entity.Apartment;
import com.example.smartsocietyai.apartment.repository.ApartmentRepository;
import com.example.smartsocietyai.auth.reposiotry.UserSocietyAccessRepository;
import com.example.smartsocietyai.common.security.CurrentUserService;
import com.example.smartsocietyai.resident.entity.Resident;
import com.example.smartsocietyai.resident.repository.ResidentRepository;
import com.example.smartsocietyai.society.SocietyMapper;
import com.example.smartsocietyai.society.dto.*;
import com.example.smartsocietyai.society.entity.Society;
import com.example.smartsocietyai.society.repository.CustomSocietyRepository;
import com.example.smartsocietyai.society.repository.SocietyRepository;
import com.example.smartsocietyai.society.util.SocietyRoles;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional
@RequiredArgsConstructor
public class SocietyService {

    private final SocietyRepository societyRepository;
    private final SocietyMapper societyMapper;
    private final CustomSocietyRepository customSocietyRepository;
    private final ApartmentRepository apartmentRepository;
    private final ResidentRepository residentRepository;
    private final SocietyAuthorizationService societyAuthorizationService;
    private final CurrentUserService currentUserService;
    private final UserSocietyAccessRepository userSocietyAccessRepository;

    public SocietyResponse createSociety(SocietyRequest request) {
        requirePlatformAdministrator();
        if (societyRepository.findByCode(request.code()).isPresent()) {
            throw new IllegalArgumentException("Society code already exists: " + request.code());
        }
        Society society = new Society(request.code(), request.name(), request.address());
        return toResponse(societyRepository.save(society));
    }

    /**
     * Returns only societies the authenticated user is actively assigned to.
     */
    @Transactional(readOnly = true)
    public List<SocietyResponse> getAllSocieties() {
        return getMySocieties();
    }

    private SocietyResponse toResponse(Society society) {
        return new SocietyResponse(society.getId(), society.getCode(), society.getName(),
                society.getAddress(), society.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public SocietyResponse getSocietyDetails(Long societyId) {
        Long userId = currentUserService.getCurrentUserId();
        societyAuthorizationService.validateSocietyAccess(userId, societyId, SocietyRoles.ALL_MEMBERS);
        return societyRepository.findById(societyId)
                .filter(Society::getActive)
                .map(this::toResponse)
                .orElseThrow(() -> new NoSuchElementException("Society not found: " + societyId));
    }

    @Transactional(readOnly = true)
    public Society getSocietyById(Long societyId) {
        Long userId = currentUserService.getCurrentUserId();
        societyAuthorizationService.validateSocietyAccess(userId, societyId, SocietyRoles.ALL_MEMBERS);
        return societyRepository.findById(societyId)
                .filter(Society::getActive)
                .orElseThrow(() -> new NoSuchElementException("Society not found: " + societyId));
    }

    public SocietyResponse updateSociety(SocietyRequest request) {
        if (request.id() == null || request.id() <= 0) {
            throw new IllegalArgumentException("A valid society ID is required.");
        }
        Long userId = currentUserService.getCurrentUserId();
        Society society = societyRepository.findById(request.id())
                .filter(Society::getActive)
                .orElseThrow(() -> new NoSuchElementException("Society not found"));
        societyAuthorizationService.validateSocietyAccess(userId, society.getId(), List.of(SocietyRoles.ADMIN));
        societyMapper.toSocietyEntity(request, society);
        return toResponse(societyRepository.save(society));
    }

    @Transactional(readOnly = true)
    public SearchSocietyResponse searchSociety(SearchSocietyRequest request) {
        SearchSocietyResponse response = new SearchSocietyResponse();
        response.setResponseData(customSocietyRepository.searchSociety(request));
        return response;
    }

    public DeleteSocietyResponse deleteBySocietyId(Long societyId) {
        Long userId = currentUserService.getCurrentUserId();
        Society society = societyRepository.findById(societyId)
                .filter(Society::getActive)
                .orElseThrow(() -> new NoSuchElementException("Society not found"));
        societyAuthorizationService.validateSocietyAccess(userId, societyId, List.of(SocietyRoles.ADMIN));

        LocalDateTime deletedAt = LocalDateTime.now();
        List<Apartment> apartments = apartmentRepository.findBySocietyId(societyId);
        for (Apartment apartment : apartments) {
            for (Resident resident : residentRepository.findByApartment_Id(apartment.getId())) {
                resident.setActive(false);
                resident.setDeletedAt(deletedAt);
            }
            apartment.setActive(false);
            apartment.setDeletedAt(deletedAt);
        }
        society.setActive(false);
        society.setDeletedAt(deletedAt);
        return DeleteSocietyResponse.builder().societyId(societyId).build();
    }

    @Transactional(readOnly = true)
    public List<SocietyResponse> getMySocieties() {
        Long userId = currentUserService.getCurrentUserId();
        List<Long> societyIds = userSocietyAccessRepository.findActiveSocietyIdsByUserId(userId);
        return societyRepository.findAllById(societyIds).stream()
                .filter(society -> Boolean.TRUE.equals(society.getActive()))
                .map(this::toResponse)
                .toList();
    }

    private void requirePlatformAdministrator() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean platformAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_PLATFORM_ADMIN".equals(authority.getAuthority()));
        if (!platformAdmin) {
            throw new AccessDeniedException(
                    "Society creation requires a platform administrator. Configure this authority in your identity model first.");
        }
    }
}
