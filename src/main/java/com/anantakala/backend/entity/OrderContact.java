package com.anantakala.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OrderContact {

    @Column(
            name = "contact_name",
            nullable = false,
            length = 150,
            updatable = false
    )
    private String name;

    @Column(
            name = "contact_email",
            nullable = false,
            length = 254,
            updatable = false
    )
    private String email;

    @Column(
            name = "contact_phone",
            nullable = false,
            length = 20,
            updatable = false
    )
    private String phone;

}
