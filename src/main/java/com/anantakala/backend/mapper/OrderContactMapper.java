package com.anantakala.backend.mapper;

import com.anantakala.backend.dto.order.OrderContactRequest;
import com.anantakala.backend.dto.order.OrderContactResponse;
import com.anantakala.backend.entity.OrderContact;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface OrderContactMapper {

    OrderContact toEntity(OrderContactRequest request);

    OrderContactResponse toResponse(OrderContact contact);

}
