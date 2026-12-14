package com.example.smartsocietyai.payment.repository;

import com.example.smartsocietyai.payment.entity.Payment;
import com.example.smartsocietyai.payment.util.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository
        extends JpaRepository<Payment, Long> {


    long countByApartment_Society_IdAndStatus(
            Long societyId,
            PaymentStatus status);

    List<Payment> findByApartment_Id(Long apartmentId);

    Page<Payment> findByApartment_Id(
            Long apartmentId,
            Pageable pageable);

    List<Payment> findByApartment_Society_IdAndStatus(
            Long societyId,
            PaymentStatus status);

    boolean existsByApartment_IdAndBillingPeriodAndStatusNot(
            Long apartmentId,
            String billingPeriod,
            PaymentStatus status
    );
}
