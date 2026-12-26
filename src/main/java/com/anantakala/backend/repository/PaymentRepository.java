package com.anantakala.backend.repository;

import com.anantakala.backend.entity.Payment;
import com.anantakala.backend.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByProviderPaymentId(String providerPaymentId);

    List<Payment> findByPaymentOrder_IdOrderByCreatedAtDescIdDesc(UUID paymentOrderId);

    boolean existsByPaymentOrder_IdAndStatus(
            UUID paymentOrderId,
            PaymentStatus status);
}
