package com.anantakala.backend.dto.useraddress;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserAddressRequest(

        @NotBlank(message = "Recipient name is required")
        @Size(max = 150)
        String recipientName,

        @NotBlank(message = "Recipient phone is required")
        @Pattern(
                regexp = "^\\+91[6-9][0-9]{9}$",
                message = "Invalid Indian phone number"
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
        @Pattern(
                regexp = "^[1-9][0-9]{5}$",
                message = "Invalid Indian postal code"
        )
        String postalCode,

        @NotBlank(message = "Country is required")
        @Pattern(
                regexp = "^IN$",
                message = "Only India is supported"
        )
        String country,

        @Size(max = 50)
        String label

) {
}
