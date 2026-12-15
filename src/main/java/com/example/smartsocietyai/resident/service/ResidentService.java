package com.example.smartsocietyai.resident.service;

import com.example.smartsocietyai.apartment.entity.Apartment;
import com.example.smartsocietyai.apartment.repository.ApartmentRepository;
import com.example.smartsocietyai.resident.ResidentMapper;
import com.example.smartsocietyai.resident.ResidentSpecification;
import com.example.smartsocietyai.resident.dto.*;
import com.example.smartsocietyai.resident.entity.Resident;
import com.example.smartsocietyai.resident.repository.ResidentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.example.smartsocietyai.common.security.CurrentUserService;
import com.example.smartsocietyai.society.service.SocietyAuthorizationService;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional
@RequiredArgsConstructor
public class ResidentService {

    private final ResidentRepository residentRepository;
    private final ApartmentRepository apartmentRepository;
    private final ResidentMapper residentMapper;
    private final SocietyAuthorizationService societyAuthorizationService;
    private final CurrentUserService currentUserService;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("firstName", "lastName", "email", "phoneNumber");



    public ResidentResponse createResident(Long apartmentId, ResidentRequest request) {
        Apartment apartment = apartmentRepository.findById(apartmentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Apartment not found"
                ));

        Resident resident = new Resident(
                request.firstName(), request.lastName(), request.email(),
                request.phone(), apartment
        );

        return toResponse(residentRepository.save(resident));
    }

    @Transactional(readOnly = true)
    public List<ResidentResponse> getResidents(Long apartmentId) {
        if (!apartmentRepository.existsById(apartmentId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Apartment not found"
            );
        }

        return residentRepository.findByApartment_Id(apartmentId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private ResidentResponse toResponse(Resident resident) {
        return new ResidentResponse(
                resident.getId(), resident.getFirstName(), resident.getLastName(),
                resident.getEmail(), resident.getPhone(), resident.getApartment().getId()
        );
    }

    @Transactional
    public DeleteResidentResponse deleteByResidentId(Long residentId) {
        Optional<Resident> resident = residentRepository.findById(residentId);
        if (resident.isPresent()) {
            resident.get().setActive(false);
            residentRepository.save(resident.get());
        }
        return new DeleteResidentResponse(residentId);
    }

    @Transactional
    public ResidentResponse updateResident(Long residentId, ResidentRequest request) {
        Resident resident = residentRepository.findById(residentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Resident not found"
                ));

        residentMapper.toResidentEntity(request, resident);
        return toResponse(residentRepository.save(resident));
    }

    @Transactional(readOnly = true)
    public ResidentResponse getResidentDetails(Long residentId) {
        Optional<Resident> resident = residentRepository.findById(residentId);
        return resident.map(this::toResponse).orElse(null);
    }

    @Transactional
    public SearchResidentResponse searchResidents(SearchResidentRequest request) {

        if (request.getPageNo() < 0 || request.getPageSize() <= 0) {
            throw new IllegalArgumentException("Page number and request page size must be greater than zero");
        }
        SearchResidentResponse response = new SearchResidentResponse();

        if (request.getPageSize() < 1 || request.getPageSize() > 1000) {
            throw new IllegalArgumentException("Page size must be greater than 1 and less than 1000");
        }

        if (!ALLOWED_SORT_FIELDS.contains(request.getSortBy())) {
            throw new IllegalArgumentException("Invalid sort by: " + request.getSortBy());
        }
        Sort.Direction sortDirection;
        try {

            sortDirection = Sort.Direction.fromString(request.getSortOrder());

        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Sort direction must be either ASC or DESC");
        }

        //Pagination and Sorting
        Pageable pageable = PageRequest.of(request.getPageNo(), request.getPageSize(), Sort.by(sortDirection, request.getSortBy()));

        //Dynamic filtering

        Specification<Resident> specification = ResidentSpecification.hasFirstName(request.getFirstName())
                .and(ResidentSpecification.hasLastName(request.getLastName())).and(ResidentSpecification.hasId(request.getId()))
                .and(ResidentSpecification.hasPhoneNumber(request.getPhone())).and(ResidentSpecification.hasEmail(request.getEmail())).
                and(ResidentSpecification.hasApartmentId(request.getApartmentId()));

        Page<Resident> page = residentRepository.findAll(specification, pageable);
        response.setResponseData(page.map(this::toResponse).getContent());
        return response;
    }

    @Transactional(readOnly = true)
    public long countResidentsBySocietyId(Long societyId) {

        Long userId = currentUserService.getCurrentUserId();

        societyAuthorizationService.validateSocietyAccess(
                userId,
                societyId,
                List.of("ADMIN", "MANAGER", "RESIDENT")
        );

        return residentRepository
                .countByApartment_Society_IdAndActiveTrue(societyId);
    }

    @Transactional(readOnly = true)
    public Resident findResidentByApartment(
            Long societyId,
            String apartmentNumber) {

        return residentRepository
                .findByApartment_Society_IdAndApartment_ApartmentNumber(
                        societyId, apartmentNumber)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Resident not found for apartment "
                                        + apartmentNumber));
    }
    @Transactional(readOnly = true)
    public List<Resident> findAccessibleResidentsByApartmentNumber(
            Long userId,
            String apartmentNumber) {

        return residentRepository.findAccessibleResidentsByApartmentNumber(
                userId,
                apartmentNumber,
                List.of("ADMIN", "MANAGER")
        );
    }
}
