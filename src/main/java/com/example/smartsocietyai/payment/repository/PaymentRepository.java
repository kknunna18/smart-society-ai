package com.example.smartsocietyai.payment.repository;

import com.example.smartsocietyai.payment.entity.Payment;
import com.example.smartsocietyai.payment.util.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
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
              AND (:status IS NULL OR p.status = :status)
              AND (:apartmentId IS NULL OR a.id = :apartmentId)
              AND (CAST(:fromDate AS date) IS NULL OR p.dueDate >= :fromDate)
              AND (CAST(:toDate AS date) IS NULL OR p.dueDate <= :toDate)
              AND (LOWER(p.description) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(a.apartmentNumber) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Payment> findSocietyPayments(
            @Param("societyId") Long societyId,
            @Param("status") PaymentStatus status,
            @Param("apartmentId") Long apartmentId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("search") String search,
            Pageable pageable);

    @Query("""
            SELECT
              COALESCE(SUM(p.amount), 0),
              COALESCE(SUM(CASE WHEN p.status = com.example.smartsocietyai.payment.util.PaymentStatus.PAID THEN p.amount ELSE 0 END), 0),
              COALESCE(SUM(CASE WHEN p.status IN (com.example.smartsocietyai.payment.util.PaymentStatus.PENDING, com.example.smartsocietyai.payment.util.PaymentStatus.OVERDUE) THEN p.amount ELSE 0 END), 0),
              COALESCE(SUM(CASE WHEN p.status = com.example.smartsocietyai.payment.util.PaymentStatus.OVERDUE THEN p.amount ELSE 0 END), 0),
              COUNT(p),
              COALESCE(SUM(CASE WHEN p.status = com.example.smartsocietyai.payment.util.PaymentStatus.PAID THEN 1 ELSE 0 END), 0),
              COALESCE(SUM(CASE WHEN p.status = com.example.smartsocietyai.payment.util.PaymentStatus.PENDING THEN 1 ELSE 0 END), 0),
              COALESCE(SUM(CASE WHEN p.status = com.example.smartsocietyai.payment.util.PaymentStatus.OVERDUE THEN 1 ELSE 0 END), 0)
            FROM Payment p
            JOIN p.apartment a
            JOIN a.society s
            WHERE s.id = :societyId
              AND s.active = true
              AND a.active = true
              AND p.status <> com.example.smartsocietyai.payment.util.PaymentStatus.CANCELLED
              AND (CAST(:fromDate AS date) IS NULL OR p.dueDate >= :fromDate)
              AND (CAST(:toDate AS date) IS NULL OR p.dueDate <= :toDate)
            """)
    List<Object[]> getSocietyPaymentSummary(
            @Param("societyId") Long societyId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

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
