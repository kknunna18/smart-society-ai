package com.example.smartsocietyai.resident.repository;

import com.example.smartsocietyai.resident.entity.Resident;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ResidentRepository extends JpaRepository<Resident, Long>, JpaSpecificationExecutor<Resident> {
    List<Resident> findByApartment_Id(Long apartmentId);

    long countByApartment_Society_IdAndActiveTrue(Long societyId);

    Optional<Resident>
    findByApartment_Society_IdAndApartment_ApartmentNumber(
            Long societyId,
            String apartmentNumber
    );

    @Query("""
            SELECT r
            FROM Resident r
            JOIN FETCH r.apartment a
            JOIN FETCH a.society s
            WHERE LOWER(a.apartmentNumber) = LOWER(:apartmentNumber)
              AND s.active = true
              AND EXISTS (
                  SELECT usa.id
                  FROM UserSocietyAccess usa
                  WHERE usa.user.id = :userId
                    AND usa.society.id = s.id
                    AND usa.active = true
                    AND usa.role IN :roles
              )
            """)
    List<Resident> findAccessibleResidentsByApartmentNumber(
            @Param("userId") Long userId,
            @Param("apartmentNumber") String apartmentNumber,
            @Param("roles") List<String> roles
    );

    @Query("""
                SELECT r
                FROM Resident r
                JOIN FETCH r.apartment a
                JOIN FETCH a.society s
                WHERE LOWER(TRIM(a.apartmentNumber)) =
                      LOWER(TRIM(:apartmentNumber))
                  AND s.id = :societyId
                  AND s.active = true
            """)
    List<Resident> findByApartmentAndSociety(
            String apartmentNumber,
            Long societyId);

    Optional<Resident> findByUser_IdAndApartment_IdAndActiveTrue(
            Long userId,
            Long apartmentId
    );
}
