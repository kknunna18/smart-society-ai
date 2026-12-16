package com.example.smartsocietyai.apartment.service;

import com.example.smartsocietyai.apartment.dto.ApartmentRequest;
import com.example.smartsocietyai.apartment.dto.ApartmentResponse;
import com.example.smartsocietyai.apartment.entity.Apartment;
import com.example.smartsocietyai.apartment.repository.ApartmentRepository;
import com.example.smartsocietyai.common.security.CurrentUserService;
import com.example.smartsocietyai.society.entity.Society;
import com.example.smartsocietyai.society.repository.SocietyRepository;
import com.example.smartsocietyai.society.service.SocietyAuthorizationService;
import com.example.smartsocietyai.society.util.SocietyRoles;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class ApartmentService {

    private final ApartmentRepository apartmentRepository;
    private final SocietyRepository societyRepository;
    private final CurrentUserService currentUserService;
    private final SocietyAuthorizationService societyAuthorizationService;

    public ApartmentService(
            ApartmentRepository apartmentRepository,
            SocietyRepository societyRepository,
            CurrentUserService currentUserService,
            SocietyAuthorizationService societyAuthorizationService) {
        this.apartmentRepository = apartmentRepository;
        this.societyRepository = societyRepository;
        this.currentUserService = currentUserService;
        this.societyAuthorizationService = societyAuthorizationService;
    }

    public ApartmentResponse createApartment(Long societyId, ApartmentRequest request) {
        Long userId = currentUserService.getCurrentUserId();
        Society society = societyRepository.findById(societyId)
                .filter(Society::getActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Society not found"));

        societyAuthorizationService.validateSocietyAccess(
                userId, societyId, SocietyRoles.MANAGEMENT);

        Apartment apartment = new Apartment(
                request.apartmentNumber(), request.floorNumber(), society);
        return toResponse(apartmentRepository.save(apartment));
    }

    @Transactional(readOnly = true)
    public List<ApartmentResponse> getApartments(Long societyId) {
        Long userId = currentUserService.getCurrentUserId();
        Society society = societyRepository.findById(societyId)
                .filter(Society::getActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Society not found"));

        // This endpoint returns the society-wide apartment directory; management roles only.
        societyAuthorizationService.validateSocietyAccess(
                userId, society.getId(), SocietyRoles.MANAGEMENT);

        return apartmentRepository.findBySocietyId(societyId).stream()
                .filter(apartment -> Boolean.TRUE.equals(apartment.getActive()))
                .map(this::toResponse)
                .toList();
    }

    private ApartmentResponse toResponse(Apartment apartment) {
        return new ApartmentResponse(
                apartment.getId(), apartment.getApartmentNumber(),
                apartment.getFloorNumber(), apartment.getSociety().getId());
    }

    @Transactional(readOnly = true)
    public Apartment findAccessibleApartment(
            Long userId, String apartmentNumber, Long societyId) {
        return apartmentRepository.findAccessibleApartment(
                        userId, apartmentNumber, societyId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Apartment not found or you do not have permission to access it"));
    }
}
