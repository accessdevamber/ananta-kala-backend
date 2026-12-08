package com.anantakala.backend.dto.order;

public record OrderContactResponse(

        String name,
        String email,
        String phone
) {
}