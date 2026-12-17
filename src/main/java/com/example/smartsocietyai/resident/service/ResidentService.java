package com.example.smartsocietyai.resident.service;

import com.example.smartsocietyai.apartment.entity.Apartment;
import com.example.smartsocietyai.apartment.repository.ApartmentRepository;
import com.example.smartsocietyai.auth.entity.UserAccount;
import com.example.smartsocietyai.auth.reposiotry.UserAccountRepository;
import com.example.smartsocietyai.common.security.CurrentUserService;
import com.example.smartsocietyai.resident.ResidentMapper;
import com.example.smartsocietyai.resident.ResidentSpecification;
import com.example.smartsocietyai.resident.dto.*;
import com.example.smartsocietyai.resident.entity.Resident;
import com.example.smartsocietyai.resident.repository.ResidentRepository;
import com.example.smartsocietyai.society.service.SocietyAuthorizationService;
import com.example.smartsocietyai.society.util.SocietyRoles;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional
@RequiredArgsConstructor
public class ResidentService {

    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of("firstName", "lastName", "email", "phone", "phoneNumber");

    private final ResidentRepository residentRepository;
    private final ApartmentRepository apartmentRepository;
    private final ResidentMapper residentMapper;
    private final SocietyAuthorizationService societyAuthorizationService;
    private final CurrentUserService currentUserService;
    private final UserAccountRepository userAccountRepository;

    public ResidentResponse createResident(Long apartmentId, ResidentRequest request) {
        Long userId = currentUserService.getCurrentUserId();
        Apartment apartment = getActiveApartment(apartmentId);
        requireManagementAccess(userId, apartment.getSociety().getId());

        UserAccount userAccount = userAccountRepository.findByEmail(request.email()).
                orElseThrow(() ->  new IllegalArgumentException("UserAccount cannot Found."));

        Resident resident = new Resident(
                request.firstName(), request.lastName(), request.email(),
                request.phone(), apartment,userAccount);
        return toResponse(residentRepository.save(resident));
    }

    @Transactional(readOnly = true)
    public List<ResidentResponse> getResidents(Long apartmentId) {
        Long userId = currentUserService.getCurrentUserId();
        Apartment apartment = getActiveApartment(apartmentId);
        Long societyId = apartment.getSociety().getId();

        societyAuthorizationService.validateSocietyAccess(
                userId, societyId, SocietyRoles.ALL_MEMBERS);

        if (societyAuthorizationService.hasSocietyAccess(
                userId, societyId, SocietyRoles.MANAGEMENT)) {
            return residentRepository.findByApartment_IdAndActiveTrueOrderByIdAsc(apartmentId)
                    .stream().map(this::toResponse).toList();
        }

        Resident ownResident = residentRepository
                .findByUser_IdAndApartment_IdAndActiveTrue(userId, apartmentId)
                .orElseThrow(() -> new AccessDeniedException(
                        "You can only access resident details linked to your account."));
        return List.of(toResponse(ownResident));
    }

    private ResidentResponse toResponse(Resident resident) {
        return new ResidentResponse(
                resident.getId(), resident.getFirstName(), resident.getLastName(),
                resident.getEmail(), resident.getPhone(), resident.getApartment().getId());
    }

    public DeleteResidentResponse deleteByResidentId(Long residentId) {
        Long userId = currentUserService.getCurrentUserId();
        Resident resident = getActiveResident(residentId);
        requireManagementAccess(userId, resident.getApartment().getSociety().getId());
        resident.setActive(false);
        resident.setDeletedAt(LocalDateTime.now());
        residentRepository.save(resident);
        return new DeleteResidentResponse(residentId);
    }

    public ResidentResponse updateResident(Long residentId, ResidentRequest request) {
        Long userId = currentUserService.getCurrentUserId();
        Resident resident = getActiveResident(residentId);
        requireManagementAccess(userId, resident.getApartment().getSociety().getId());
        residentMapper.toResidentEntity(request, resident);
        return toResponse(residentRepository.save(resident));
    }

    @Transactional(readOnly = true)
    public ResidentResponse getResidentDetails(Long residentId) {
        Long userId = currentUserService.getCurrentUserId();
        Resident resident = getActiveResident(residentId);
        Long societyId = resident.getApartment().getSociety().getId();
        societyAuthorizationService.validateSocietyAccess(
                userId, societyId, SocietyRoles.ALL_MEMBERS);

        boolean manager = societyAuthorizationService.hasSocietyAccess(
                userId, societyId, SocietyRoles.MANAGEMENT);
        if (!manager && (resident.getUser() == null
                || !userId.equals(resident.getUser().getId()))) {
            throw new AccessDeniedException("You cannot access this resident record.");
        }
        return toResponse(resident);
    }

    @Transactional(readOnly = true)
    public SearchResidentResponse searchResidents(SearchResidentRequest request) {
        Long userId = currentUserService.getCurrentUserId();
        int pageNo = request.getPageNo() == null ? 0 : request.getPageNo();
        int pageSize = request.getPageSize() == null ? 20 : request.getPageSize();
        if (pageNo < 0) {
            throw new IllegalArgumentException("Page number cannot be negative.");
        }
        if (pageSize < 1 || pageSize > 100) {
            throw new IllegalArgumentException("Page size must be between 1 and 100.");
        }

        String requestedSort = request.getSortBy();
        if (requestedSort == null || requestedSort.isBlank()) {
            requestedSort = "firstName";
        }
        if (!ALLOWED_SORT_FIELDS.contains(requestedSort)) {
            throw new IllegalArgumentException("Invalid sort field: " + requestedSort);
        }
        String sortField = "phoneNumber".equals(requestedSort) ? "phone" : requestedSort;

        Sort.Direction direction;
        try {
            direction = request.getSortOrder() == null
                    ? Sort.Direction.ASC
                    : Sort.Direction.fromString(request.getSortOrder());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Sort direction must be ASC or DESC.");
        }

        Pageable pageable = PageRequest.of(pageNo, pageSize, Sort.by(direction, sortField));
        Specification<Resident> specification = ResidentSpecification.accessibleToUser(userId)
                .and(ResidentSpecification.hasFirstName(request.getFirstName()))
                .and(ResidentSpecification.hasLastName(request.getLastName()))
                .and(ResidentSpecification.hasId(request.getId()))
                .and(ResidentSpecification.hasPhoneNumber(request.getPhone()))
                .and(ResidentSpecification.hasEmail(request.getEmail()))
                .and(ResidentSpecification.hasApartmentId(request.getApartmentId()));

        Page<Resident> page = residentRepository.findAll(specification, pageable);
        SearchResidentResponse response = new SearchResidentResponse();
        response.setResponseData(page.map(this::toResponse).getContent());
        return response;
    }

    @Transactional(readOnly = true)
    public long countResidentsBySocietyId(Long societyId) {
        Long userId = currentUserService.getCurrentUserId();
        societyAuthorizationService.validateSocietyAccess(
                userId, societyId, SocietyRoles.ALL_MEMBERS);
        return residentRepository.countByApartment_Society_IdAndActiveTrue(societyId);
    }

    @Transactional(readOnly = true)
    public Resident findResidentByApartment(Long societyId, String apartmentNumber) {
        Long userId = currentUserService.getCurrentUserId();
        societyAuthorizationService.validateSocietyAccess(
                userId, societyId, SocietyRoles.MANAGEMENT);
        return residentRepository
                .findByApartment_Society_IdAndApartment_ApartmentNumber(societyId, apartmentNumber)
                .filter(Resident::getActive)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Resident not found for apartment " + apartmentNumber));
    }

    @Transactional(readOnly = true)
    public List<Resident> findAccessibleResidentsByApartmentNumber(
            Long userId, String apartmentNumber) {
        if (userId == null) {
            throw new AccessDeniedException("Authenticated user is required.");
        }
        return residentRepository.findAccessibleResidentsByApartmentNumber(
                userId, apartmentNumber, SocietyRoles.MANAGEMENT);
    }

    private Apartment getActiveApartment(Long apartmentId) {
        if (apartmentId == null || apartmentId <= 0) {
            throw new IllegalArgumentException("Invalid apartment ID.");
        }
        Apartment apartment = apartmentRepository.findById(apartmentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Apartment not found"));
        if (!Boolean.TRUE.equals(apartment.getActive())
                || !Boolean.TRUE.equals(apartment.getSociety().getActive())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Apartment not found");
        }
        return apartment;
    }

    private Resident getActiveResident(Long residentId) {
        return residentRepository.findById(residentId)
                .filter(Resident::getActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Resident not found"));
    }

    private void requireManagementAccess(Long userId, Long societyId) {
        societyAuthorizationService.validateSocietyAccess(
                userId, societyId, SocietyRoles.MANAGEMENT);
    }
}
