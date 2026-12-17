package com.example.smartsocietyai.payment.repository;

import com.example.smartsocietyai.payment.entity.PendingPaymentAction;
import com.example.smartsocietyai.payment.util.PendingPaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PendingPaymentActionRepository
        extends JpaRepository<PendingPaymentAction, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p
            FROM PendingPaymentAction p
            JOIN FETCH p.apartment a
            JOIN FETCH a.society s
            WHERE p.id = :actionId
              AND p.userId = :userId
              AND p.conversationId = :conversationId
              AND s.id = :societyId
            """)
    Optional<PendingPaymentAction> findForConfirmation(
            @Param("actionId") UUID actionId,
            @Param("userId") Long userId,
            @Param("conversationId") String conversationId,
            @Param("societyId") Long societyId
    );

    @Query("""
            SELECT p
            FROM PendingPaymentAction p
            JOIN FETCH p.apartment a
            JOIN FETCH a.society s
            WHERE p.userId = :userId
              AND p.conversationId = :conversationId
              AND s.id = :societyId
              AND p.status = :status
            ORDER BY p.createdAt DESC
            """)
    List<PendingPaymentAction> findPendingForConversation(
            @Param("userId") Long userId,
            @Param("conversationId") String conversationId,
            @Param("societyId") Long societyId,
            @Param("status") PendingPaymentStatus status
    );

    boolean existsByApartment_IdAndBillingPeriodAndStatus(
            Long apartmentId,
            String billingPeriod,
            PendingPaymentStatus status
    );
}
