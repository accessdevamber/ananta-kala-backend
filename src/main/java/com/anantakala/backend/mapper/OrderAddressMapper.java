package com.anantakala.backend.mapper;

import com.anantakala.backend.dto.order.OrderAddressRequest;
import com.anantakala.backend.dto.order.OrderAddressResponse;
import com.anantakala.backend.entity.OrderAddress;
import com.anantakala.backend.entity.UserAddress;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderAddressMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "order", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    OrderAddress toEntity(OrderAddressRequest request);

    // NEW: Create snapshot from saved UserAddress

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "order", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    OrderAddress toEntity(UserAddress userAddress);

    OrderAddressResponse toResponse(OrderAddress orderAddress);
}
