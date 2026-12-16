package com.anantakala.backend.dto.email;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendEmailRequest(

        @NotBlank(message = "Recipient email is required")
        @Email(message = "Invalid email address")
        @Size(max = 254)
        String to,

        @NotBlank(message = "Subject is required")
        @Size(max = 200)
        String subject,

        @NotBlank(message = "Email body is required")
        @Size(max = 10000)
        String body

) {
}
