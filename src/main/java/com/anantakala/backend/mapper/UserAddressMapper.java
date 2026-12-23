package com.anantakala.backend.mapper;

import com.anantakala.backend.dto.useraddress.UserAddressRequest;
import com.anantakala.backend.dto.useraddress.UserAddressResponse;
import com.anantakala.backend.entity.UserAddress;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface UserAddressMapper {

    @Mapping(target = "userId", source = "user.id")
    UserAddressResponse toResponse(UserAddress address);


    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "defaultAddress", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)

    @Mapping(
            target = "recipientName",
            qualifiedByName = "strip"
    )
    @Mapping(
            target = "addressLine1",
            qualifiedByName = "strip"
    )
    @Mapping(
            target = "addressLine2",
            qualifiedByName = "blankToNull"
    )
    @Mapping(
            target = "city",
            qualifiedByName = "strip"
    )
    @Mapping(
            target = "state",
            qualifiedByName = "strip"
    )
    @Mapping(
            target = "label",
            qualifiedByName = "blankToNull"
    )
    void updateEntity(
            UserAddressRequest request,
            @MappingTarget UserAddress address
    );


    @Named("strip")
    default String strip(String value) {

        return value == null
                ? null
                : value.strip();
    }


    @Named("blankToNull")
    default String blankToNull(String value) {

        return value == null || value.isBlank()
                ? null
                : value.strip();
    }
}