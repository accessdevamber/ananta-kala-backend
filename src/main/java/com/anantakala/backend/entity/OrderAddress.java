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
@Table(name = "order_addresses", schema = "public")
@Getter
@Setter
@NoArgsConstructor
@Slf4j
public class OrderAddress {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;


    // Relationship with Order

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "order_id",
            nullable = false,
            unique = true,
            updatable = false,
            foreignKey = @ForeignKey(
                    name = "fk_order_addresses_order"
            )
    )
    private Order order;


    // Recipient details

    @Column(
            name = "recipient_name",
            nullable = false,
            length = 150,
            updatable = false
    )
    private String recipientName;


    @Column(
            name = "recipient_phone",
            nullable = false,
            length = 20,
            updatable = false
    )
    private String recipientPhone;


    // Shipping address details

    @Column(
            name = "address_line1",
            nullable = false,
            length = 255,
            updatable = false
    )
    private String addressLine1;


    @Column(
            name = "address_line2",
            length = 255,
            updatable = false
    )
    private String addressLine2;


    @Column(
            name = "city",
            nullable = false,
            length = 100,
            updatable = false
    )
    private String city;


    @Column(
            name = "state",
            nullable = false,
            length = 100,
            updatable = false
    )
    private String state;


    @Column(
            name = "postal_code",
            nullable = false,
            length = 20,
            updatable = false
    )
    private String postalCode;


    @Column(
            name = "country",
            nullable = false,
            length = 2,
            updatable = false
    )
    private String country = "IN";


    // Audit fields

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;


    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;


    // Lifecycle callbacks

    @PrePersist
    public void prePersist() {

        if (id == null) {
            //id = UuidCreator.getTimeOrderedEpoch();
            id = UuidV7Generator.generate();
        }

        Instant now = Instant.now();

        createdAt = now;
        updatedAt = now;

        log.info("Persisting OrderAddress with ID: {}", id);
    }


    @PreUpdate
    public void preUpdate() {

        log.info("Inside preUpdate()");
        updatedAt = Instant.now();
        log.info("Updating OrderAddress with ID: {}", id);
    }

}
