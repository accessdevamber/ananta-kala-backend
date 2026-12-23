package com.anantakala.backend.dto.useraddress;

import java.time.Instant;
import java.util.UUID;

public record UserAddressResponse(

        UUID id,
        UUID userId,
        String recipientName,
        String recipientPhone,
        String addressLine1,
        String addressLine2,
        String city,
        String state,
        String postalCode,
        String country,
        String label,
        boolean defaultAddress,
        Instant createdAt,
        Instant updatedAt

) {
}