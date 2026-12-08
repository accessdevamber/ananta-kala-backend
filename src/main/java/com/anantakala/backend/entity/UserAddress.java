package com.anantakala.backend.entity;

import com.anantakala.backend.util.UuidV7Generator;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_addresses", schema = "public")
@Getter
@Setter
@NoArgsConstructor
@Slf4j
public class UserAddress {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(
                    name = "fk_user_addresses_user"
            )
    )
    private User user;


    @Column(name = "recipient_name", nullable = false, length = 150)
    private String recipientName;


    @Column(name = "recipient_phone", nullable = false, length = 20)
    private String recipientPhone;


    @Column(name = "address_line1", nullable = false, length = 255)
    private String addressLine1;


    @Column(name = "address_line2", length = 255)
    private String addressLine2;


    @Column(name = "city", nullable = false, length = 100)
    private String city;


    @Column(name = "state", nullable = false, length = 100)
    private String state;


    @Column(name = "postal_code", nullable = false, length = 20)
    private String postalCode;


    @Column(name = "country", nullable = false, length = 2)
    private String country = "IN";


    @Column(name = "label", length = 50)
    private String label;


    @Column(name = "is_default", nullable = false)
    private boolean defaultAddress = false;


    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;


    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;


    @PrePersist
    public void prePersist() {

        if (id == null) {
            id = UuidV7Generator.generate();
        }

        log.info("UUIDV7 id generated : {}", id);
        Instant now = Instant.now();

        if (createdAt == null) {
            createdAt = now;
        }

        updatedAt = now;
    }


    @PreUpdate
    public void preUpdate() {
        log.info("Inside preUpdate()");
        updatedAt = Instant.now();
    }
}