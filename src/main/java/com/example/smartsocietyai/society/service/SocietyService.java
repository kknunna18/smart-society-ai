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
import lombok.RequiredArgsConstructor;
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
        if (societyRepository.findByCode(request.code()).isPresent()) {
            throw new IllegalArgumentException(
                    "Society code already exists: " + request.code()
            );
        }

        Society society = new Society(
                request.code(), request.name(), request.address()
        );

        return toResponse(societyRepository.save(society));
    }

    @Transactional(readOnly = true)
    public List<SocietyResponse> getAllSocieties() {
        return societyRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private SocietyResponse toResponse(Society society) {
        return new SocietyResponse(
                society.getId(), society.getCode(), society.getName(),
                society.getAddress(), society.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public SocietyResponse getSocietyDetails(Long societyId) {

        if (societyId == null || societyId <= 0) {
            throw new IllegalArgumentException("Invalid society ID");
        }

        Long userId = currentUserService.getCurrentUserId();

        societyAuthorizationService.validateSocietyAccess(
                userId,
                societyId,
                List.of("ADMIN", "MANAGER", "RESIDENT")
        );

        return societyRepository.findById(societyId)
                .map(this::toResponse)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Society not found: " + societyId
                        ));
    }


    @Transactional(readOnly = true)
    public Society getSocietyById(Long societyId) {

        Long userId = currentUserService.getCurrentUserId();

        societyAuthorizationService.validateSocietyAccess(
                userId,
                societyId,
                List.of("ADMIN", "MANAGER", "RESIDENT")
        );

        return societyRepository.findById(societyId)
                .orElseThrow(() ->
                        new NoSuchElementException("Society not found"));
    }

    @Transactional
    public SocietyResponse updateSociety(SocietyRequest request) {

        Long userId = currentUserService.getCurrentUserId();

        Society society = societyRepository.findById(request.id())
                .orElseThrow(() ->
                        new NoSuchElementException("Society not found"));

        societyAuthorizationService.validateSocietyAccess(
                userId,
                society.getId(),
                List.of("ADMIN")
        );

        societyMapper.toSocietyEntity(request, society);

        Society updated = societyRepository.save(society);

        return toResponse(updated);
    }

    @Transactional
    public SearchSocietyResponse searchSociety(SearchSocietyRequest request) {
        SearchSocietyResponse response = new SearchSocietyResponse();
        List<SearchSocietyDto> societies = customSocietyRepository.searchSociety(request);
        response.setResponseData(societies);
        return response;
    }

    public DeleteSocietyResponse deleteBySocietyId(Long societyId) {

        Long userId = currentUserService.getCurrentUserId();

        Society society = societyRepository.findById(societyId)
                .orElseThrow(() ->
                        new NoSuchElementException("Society not found"));

        societyAuthorizationService.validateSocietyAccess(
                userId,
                societyId,
                List.of("ADMIN")
        );

        List<Apartment> apartments = apartmentRepository.findBySocietyId(societyId);
        apartments.forEach(apartment -> {
            List<Resident> residents = residentRepository.findByApartment_Id(apartment.getId());
            residents.forEach(resident -> {
                resident.setActive(false);
                resident.setDeletedAt(LocalDateTime.now());
                residentRepository.save(resident);
            });
            apartment.setActive(false);
            apartment.setDeletedAt(LocalDateTime.now());
            apartmentRepository.save(apartment);
        });


        society.setActive(false);
        society.setDeletedAt(LocalDateTime.now());
        societyRepository.save(society);


        return DeleteSocietyResponse.builder().societyId(societyId).build();
    }

    @Transactional(readOnly = true)
    public List<SocietyResponse> getMySocieties() {

        Long userId = currentUserService.getCurrentUserId();

        List<Long> societyIds =
                userSocietyAccessRepository
                        .findActiveSocietyIdsByUserId(userId);

        return societyRepository.findAllById(societyIds)
                .stream()
                .map(this::toResponse)
                .toList();
    }
}
