package com.anantakala.backend.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@Slf4j
public class SecurityCurrentUserProvider implements CurrentUserProvider {

    @Override
    public Optional<UUID> getCurrentUserId() {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // No authenticated user or anonymous user
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            log.debug("No authenticated user found");

            return Optional.empty();
        }

        // Retrieve our custom principal
        if (authentication.getPrincipal() instanceof CustomUserDetails principal) {

            UUID userId = principal.getUserId();

            log.debug("Authenticated user ID: {}", userId);

            return Optional.of(userId);
        }

        throw new IllegalStateException("Unexpected authenticated principal type");
    }
}