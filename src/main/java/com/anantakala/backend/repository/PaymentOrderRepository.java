package com.anantakala.backend.repository;

import com.anantakala.backend.entity.PaymentOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, UUID> {

    Optional<PaymentOrder> findByOrder_Id(UUID orderId);

    Optional<PaymentOrder> findByProviderOrderId(String providerOrderId);

    Optional<PaymentOrder> findByReceipt(String receipt);

    boolean existsByOrder_Id(UUID orderId);

    @Query("""
        SELECT po.order.id
        FROM PaymentOrder po
        WHERE po.providerOrderId = :providerOrderId
        """)
    Optional<UUID> findOrderIdByProviderOrderId(
            @Param("providerOrderId") String providerOrderId
    );

}
