package com.anantakala.backend.mapper;

import com.anantakala.backend.dto.email.OrderItemEmailData;
import com.anantakala.backend.dto.email.OrderReceivedEmailData;
import com.anantakala.backend.entity.Order;
import com.anantakala.backend.entity.OrderItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderEmailMapper {

    @Mapping(target = "customerName", source = "contact.name")
    @Mapping(target = "customerEmail", source = "contact.email")
    @Mapping(target = "orderStatus", source = "status")
    OrderReceivedEmailData toEmailData(Order order);

    OrderItemEmailData toEmailData(OrderItem orderItem);
}
