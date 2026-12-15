package com.anantakala.backend.mapper;

import com.anantakala.backend.dto.email.OrderAddressEmailData;
import com.anantakala.backend.dto.email.OrderItemEmailData;
import com.anantakala.backend.dto.email.OrderReceivedEmailData;
import com.anantakala.backend.entity.Order;
import com.anantakala.backend.entity.OrderAddress;
import com.anantakala.backend.entity.OrderItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderEmailMapper {

    @Mapping(target = "customerName", source = "contact.name")
    @Mapping(target = "customerEmail", source = "contact.email")
    @Mapping(target = "customerPhone", source = "contact.phone")
    @Mapping(target = "orderStatus", source = "status")
    OrderReceivedEmailData toEmailData(Order order);


    OrderItemEmailData toEmailData(OrderItem orderItem);


    OrderAddressEmailData toEmailData(OrderAddress orderAddress);
}
