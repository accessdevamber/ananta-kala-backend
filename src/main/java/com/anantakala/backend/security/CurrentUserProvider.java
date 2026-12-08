package com.anantakala.backend.security;

import java.util.Optional;
import java.util.UUID;

public interface CurrentUserProvider {

    Optional<UUID> getCurrentUserId();
}
