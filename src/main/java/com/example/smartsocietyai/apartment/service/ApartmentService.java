package com.example.smartsocietyai.apartment.service;

import com.example.smartsocietyai.apartment.dto.ApartmentRequest;
import com.example.smartsocietyai.apartment.dto.ApartmentResponse;
import com.example.smartsocietyai.apartment.entity.Apartment;
import com.example.smartsocietyai.apartment.repository.ApartmentRepository;
import com.example.smartsocietyai.society.entity.Society;
import com.example.smartsocietyai.society.repository.SocietyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ApartmentService {

    private final ApartmentRepository apartmentRepository;
    private final SocietyRepository societyRepository;

    public ApartmentService(ApartmentRepository apartmentRepository,
                             SocietyRepository societyRepository) {
        this.apartmentRepository = apartmentRepository;
        this.societyRepository = societyRepository;
    }

    public ApartmentResponse createApartment(Long societyId, ApartmentRequest request) {
        Society society = societyRepository.findById(societyId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Society not found"
            ));

        Apartment apartment = new Apartment(
            request.apartmentNumber(), request.floorNumber(), society
        );

        return toResponse(apartmentRepository.save(apartment));
    }

    @Transactional(readOnly = true)
    public List<ApartmentResponse> getApartments(Long societyId) {
        if (!societyRepository.existsById(societyId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Society not found"
            );
        }

        return apartmentRepository.findBySocietyId(societyId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    private ApartmentResponse toResponse(Apartment apartment) {
        return new ApartmentResponse(
            apartment.getId(), apartment.getApartmentNumber(),
            apartment.getFloorNumber(), apartment.getSociety().getId()
        );
    }
    public Apartment findAccessibleApartment(
            Long userId,
            String apartmentNumber,
            Long societyId)
    {
        Optional<Apartment> optionalApartment = apartmentRepository.findAccessibleApartment(userId,apartmentNumber,societyId);
        return optionalApartment.orElse(null);
    }
}
