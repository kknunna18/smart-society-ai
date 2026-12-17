package com.example.smartsocietyai.payment.repository;

import com.example.smartsocietyai.payment.entity.Payment;
import com.example.smartsocietyai.payment.util.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    long countByApartment_Society_IdAndStatus(Long societyId, PaymentStatus status);

    List<Payment> findByApartment_Id(Long apartmentId);

    Page<Payment> findByApartment_Id(Long apartmentId, Pageable pageable);

    List<Payment> findByApartment_Society_IdAndStatus(Long societyId, PaymentStatus status);

    List<Payment> findByApartment_IdInAndStatus(List<Long> apartmentIds, PaymentStatus status);

    long countByApartment_IdInAndStatus(List<Long> apartmentIds, PaymentStatus status);

    boolean existsByApartment_IdAndBillingPeriodAndStatusNot(
            Long apartmentId, String billingPeriod, PaymentStatus status);

    @Query("""
            SELECT p
            FROM Payment p
            JOIN p.apartment a
            JOIN a.society s
            WHERE s.id = :societyId
              AND s.active = true
              AND a.active = true
              AND p.status = :status
            """)
    List<Payment> findActivePaymentsBySocietyAndStatus(
            @Param("societyId") Long societyId,
            @Param("status") PaymentStatus status);

    @Query("""
            SELECT COUNT(p)
            FROM Payment p
            JOIN p.apartment a
            JOIN a.society s
            WHERE s.id = :societyId
              AND s.active = true
              AND a.active = true
              AND p.status = :status
            """)
    long countActivePaymentsBySocietyAndStatus(
            @Param("societyId") Long societyId,
            @Param("status") PaymentStatus status);
}
