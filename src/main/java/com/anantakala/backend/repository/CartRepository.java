package com.anantakala.backend.repository;

import com.anantakala.backend.entity.Cart;
import com.anantakala.backend.enums.CartStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CartRepository extends JpaRepository<Cart, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cart c WHERE c.id = :cartId")
    Optional<Cart> findByIdForUpdate(@Param("cartId") UUID cartId);

    // Find registered User's specific Cart
    Optional<Cart> findByIdAndUser_Id(
            UUID cartId,
            UUID userId
    );

    // Find guest Cart
    Optional<Cart> findByIdAndUserIsNull(
            UUID cartId
    );

    // Find User's carts with a specific status
    List<Cart> findByUser_IdAndStatusOrderByCreatedAtDescIdDesc(
            UUID userId,
            CartStatus status
    );

    // Find all carts belonging to a User
    List<Cart> findByUser_IdOrderByCreatedAtDescIdDesc(
            UUID userId
    );
}

