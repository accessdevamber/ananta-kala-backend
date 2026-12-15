package com.anantakala.backend.dto.email;

public record OrderAddressEmailData(

        String recipientName,

        String recipientPhone,

        String addressLine1,

        String addressLine2,

        String city,

        String state,

        String postalCode,

        String country

) {
}
