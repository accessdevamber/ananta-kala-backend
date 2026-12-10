package com.anantakala.backend.dto.email;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OrderReceivedEmailRequest(

        @NotBlank(message = "Recipient email is required")
        @Email(message = "Invalid email address")
        @Size(max = 254)
        String to,

        @NotBlank(message = "Customer name is required")
        @Size(max = 150)
        String customerName,

        @NotBlank(message = "Order number is required")
        @Size(max = 50)
        String orderNumber,

        @NotBlank(message = "Order status is required")
        @Size(max = 20)
        String orderStatus,

        @NotBlank(message = "Total amount is required")
        @Size(max = 30)
        String totalAmount

) {
}
