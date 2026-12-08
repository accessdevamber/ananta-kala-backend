package com.anantakala.backend.dto.order;

import java.time.Instant;
import java.util.UUID;

public record OrderAddressResponse(

        UUID id,

        String recipientName,

        String recipientPhone,

        String addressLine1,

        String addressLine2,

        String city,

        String state,

        String postalCode,

        String country,

        Instant createdAt,

        Instant updatedAt

) {
}
