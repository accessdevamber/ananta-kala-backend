package com.anantakala.backend.dto.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OrderAddressRequest(

        @NotBlank(message = "Recipient name is required")
        @Size(max = 150)
        String recipientName,

        @NotBlank(message = "Recipient phone is required")
        @Size(max = 20)
        @Pattern(
                regexp = "^\\+91[6-9][0-9]{9}$",
                message = "Recipient phone must be a valid Indian mobile number with +91 country code"
        )
        String recipientPhone,

        @NotBlank(message = "Address line 1 is required")
        @Size(max = 255)
        String addressLine1,

        @Size(max = 255)
        String addressLine2,

        @NotBlank(message = "City is required")
        @Size(max = 100)
        String city,

        @NotBlank(message = "State is required")
        @Size(max = 100)
        String state,

        @NotBlank(message = "Postal code is required")
        @Size(max = 20)
        @Pattern(
                regexp = "^[1-9][0-9]{5}$",
                message = "Postal code must be a valid 6-digit Indian PIN code"
        )
        String postalCode,

        @NotBlank(message = "Country is required")
        @Pattern(
                regexp = "^IN$",
                message = "Currently shipping is supported only within India"
        )
        String country

) {
}
