package com.anantakala.backend.mapper;

import com.anantakala.backend.dto.payment.PaymentOrderResponse;
import com.anantakala.backend.entity.PaymentOrder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PaymentOrderMapper {

    @Mapping(target = "orderId", source = "paymentOrder.order.id")
    @Mapping(target = "keyId", source = "keyId")
    PaymentOrderResponse toResponse(
            PaymentOrder paymentOrder,
            String keyId
    );
}
