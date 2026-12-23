package com.anantakala.backend.dto.user;

import java.util.Set;
import java.util.UUID;

public record LoginResponse(
        UUID userId,
        String email,
        Set<String> roles,
        String accessToken,
        String tokenType,
        long expiresIn
) {
}
