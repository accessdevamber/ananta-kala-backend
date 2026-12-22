package com.anantakala.backend.repository;

import com.anantakala.backend.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    @Query("""
            SELECT u
            FROM User u
            WHERE LOWER(u.email) = LOWER(:email)
            """)
    Optional<User> findByEmailIgnoreCase(
            @Param("email") String email
    );


    @Query("""
            SELECT CASE
                WHEN COUNT(u) > 0 THEN TRUE
                ELSE FALSE
            END
            FROM User u
            WHERE LOWER(u.email) = LOWER(:email)
            """)
    boolean existsByEmailIgnoreCase(
            @Param("email") String email
    );
    //Equivalent PostgreSQL query:
    //SELECT CASE
    //    WHEN COUNT(*) > 0 THEN TRUE
    //    ELSE FALSE
    //END
    //FROM public.users
    //WHERE LOWER(email) = LOWER('aarav@example.com');



    @EntityGraph(attributePaths = "roles")
    @Query("""
            SELECT u
            FROM User u
            WHERE LOWER(u.email) = LOWER(:email)
            """)
    Optional<User> findByEmailWithRoles(
            @Param("email") String email
    );
    //Since roles are LAZY, fetching a User normally does not require Hibernate to fetch the associated Role collection immediately.
    //Without EntityGraph
    //User user = userRepository
    //        .findByEmailIgnoreCase(email)
    //        .orElseThrow();
    //
    //System.out.println(user.getRoles().size());
    //
    //
    //Typically, Hibernate executes two queries inside a transaction.
    //
    //Query 1 — Fetch User
    //SELECT *
    //FROM public.users
    //WHERE LOWER(email) = LOWER(?);
    //
    //
    //Query 2 — Fetch associated Roles
    //SELECT r.*
    //FROM public.user_roles ur
    //JOIN public.roles r
    //    ON ur.role_id = r.id
    //WHERE ur.user_id = ?;
    //
    //
    //With EntityGraph
    //User user = userRepository
    //        .findByEmailWithRoles(email)
    //        .orElseThrow();
    //
    //System.out.println(user.getRoles().size());
    //
    //
    //Hibernate will typically fetch the User and associated Roles using a single joined query.
    //
    //Simplified SQL:
    //SELECT u.*, r.*
    //FROM public.users u
    //LEFT JOIN public.user_roles ur
    //    ON u.id = ur.user_id
    //LEFT JOIN public.roles r
    //    ON ur.role_id = r.id
    //WHERE LOWER(u.email) = LOWER(?);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT u
        FROM User u
        WHERE u.id = :userId
        """)
    Optional<User> findByIdForUpdate(
            @Param("userId") UUID userId
    );

}
