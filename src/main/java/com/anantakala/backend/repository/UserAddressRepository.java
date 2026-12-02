package com.anantakala.backend.repository;

import com.anantakala.backend.entity.UserAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserAddressRepository extends JpaRepository<UserAddress, UUID> {

    List<UserAddress> findByUser_IdOrderByDefaultAddressDescCreatedAtDescIdDesc(
            UUID userId
    );
    //SELECT *
    //FROM public.user_addresses
    //WHERE user_id = ?
    //ORDER BY
    //    is_default DESC,
    //    created_at DESC,
    //    id DESC;

    Optional<UserAddress> findByIdAndUser_Id(
            UUID addressId,
            UUID userId
    );
    //SELECT *
    //FROM public.user_addresses
    //WHERE id = ?
    //AND user_id = ?;

    Optional<UserAddress> findByUser_IdAndDefaultAddressTrue(
            UUID userId
    );

    boolean existsByUser_Id(UUID userId);
    //SELECT ua.id
    //FROM public.user_addresses ua
    //WHERE ua.user_id = ?
    //FETCH FIRST ? ROWS ONLY;
    //
    //
    //The row limit will normally be 1.
    //
    //Why retrieve only one row?
    //
    //Because we only need to determine whether at least one matching record exists. We don't need to retrieve or count every matching address.


    long countByUser_Id(UUID userId);
    //SELECT COUNT(ua.id)
    //FROM public.user_addresses ua
    //WHERE ua.user_id = ?;
}
