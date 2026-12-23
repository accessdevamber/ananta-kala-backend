package com.anantakala.backend.mapper;

import com.anantakala.backend.dto.user.RegisterResponse;
import com.anantakala.backend.entity.User;
import com.anantakala.backend.entity.Role;
import org.mapstruct.Mapper;

import java.util.Set;
import java.util.stream.Collectors;

// Import RegisterResponse from your DTO package

@Mapper(componentModel = "spring")
public interface AuthMapper {

    RegisterResponse toRegisterResponse(User user);

    default Set<String> mapRoles(Set<Role> roles) {
        return roles.stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toSet());
    }
}
