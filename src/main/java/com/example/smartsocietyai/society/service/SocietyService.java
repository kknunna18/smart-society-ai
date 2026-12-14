package com.example.smartsocietyai.society.service;

import com.example.smartsocietyai.apartment.entity.Apartment;
import com.example.smartsocietyai.apartment.repository.ApartmentRepository;
import com.example.smartsocietyai.resident.entity.Resident;
import com.example.smartsocietyai.resident.repository.ResidentRepository;
import com.example.smartsocietyai.society.SocietyMapper;
import com.example.smartsocietyai.society.dto.*;
import com.example.smartsocietyai.society.entity.Society;
import com.example.smartsocietyai.society.repository.CustomSocietyRepository;
import com.example.smartsocietyai.society.repository.SocietyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
@Transactional
public class SocietyService {

    private final SocietyRepository societyRepository;
    private final SocietyMapper societyMapper;
    private final CustomSocietyRepository customSocietyRepository;
    private final ApartmentRepository apartmentRepository;
    private final ResidentRepository residentRepository;

    public SocietyService(SocietyRepository societyRepository, SocietyMapper societyMapper,
                          CustomSocietyRepository customSocietyRepository, ApartmentRepository apartmentRepository,
                          ResidentRepository residentRepository) {
        this.societyRepository = societyRepository;
        this.societyMapper = societyMapper;
        this.customSocietyRepository = customSocietyRepository;
        this.apartmentRepository = apartmentRepository;
        this.residentRepository = residentRepository;
    }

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
        return societyRepository.findById(societyId)
                .map(this::toResponse)
                .orElseThrow(() -> new NoSuchElementException(
                        "Society not found: " + societyId
                ));
    }

    @Transactional(readOnly = true)
    public Society getSocietyById(Long societyId) {
        return societyRepository.findById(societyId)
                .orElseThrow(NoSuchElementException::new);
    }

    @Transactional
    public SocietyResponse updateSociety(SocietyRequest request) {
        Optional<Society> society = societyRepository.findById(request.id());
        society.ifPresent(society1 -> {
            societyMapper.toSocietyEntity(request, society1);
        });
        assert society.orElse(null) != null;
        societyRepository.save(society.orElse(null));
        return societyMapper.toSocietyResponse(society.orElse(null));
    }

    @Transactional
    public SearchSocietyResponse searchSociety(SearchSocietyRequest request) {
        SearchSocietyResponse response = new SearchSocietyResponse();
        List<SearchSocietyDto> societies = customSocietyRepository.searchSociety(request);
        response.setResponseData(societies);
        return response;
    }

    public DeleteSocietyResponse deleteBySocietyId(Long societyId) {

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
        Optional<Society> optional = societyRepository.findById(societyId);
        optional.ifPresent(society -> {
            society.setActive(false);
            society.setDeletedAt(LocalDateTime.now());
            societyRepository.save(society);
        });

        return DeleteSocietyResponse.builder().societyId(societyId).build();
    }
}
