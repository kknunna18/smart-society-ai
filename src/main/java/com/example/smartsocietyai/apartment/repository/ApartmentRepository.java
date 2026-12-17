package com.example.smartsocietyai.apartment.repository;

import com.example.smartsocietyai.apartment.entity.Apartment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ApartmentRepository extends JpaRepository<Apartment, Long> {
    List<Apartment> findBySocietyId(Long societyId);

    @Query("""
            SELECT a
            FROM Apartment a
            JOIN FETCH a.society s
            WHERE UPPER(TRIM(a.apartmentNumber)) =
                  UPPER(TRIM(:apartmentNumber))
              AND s.id = :societyId
              AND a.active = true
              AND s.active = true
              AND EXISTS (
                  SELECT usa.id
                  FROM UserSocietyAccess usa
                  WHERE usa.user.id = :userId
                    AND usa.society.id = s.id
                    AND usa.active = true
                    AND usa.role IN ('ADMIN', 'MANAGER')
              )
            """)
    Optional<Apartment> findAccessibleApartment(
            @Param("userId") Long userId,
            @Param("apartmentNumber") String apartmentNumber,
            @Param("societyId") Long societyId
    );
}
