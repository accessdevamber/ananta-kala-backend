package com.anantakala.backend.dto.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateOrderRequest(

        @NotNull(message = "Cart ID is required")
        UUID cartId,

        @NotNull(message = "Contact details are required")
        @Valid
        OrderContactRequest contact,

        UUID shippingAddressId,

        @Valid
        OrderAddressRequest shippingAddress
) {
}
