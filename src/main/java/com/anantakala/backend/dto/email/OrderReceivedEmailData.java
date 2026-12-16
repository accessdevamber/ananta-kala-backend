package com.anantakala.backend.dto.email;

import com.anantakala.backend.enums.OrderStatus;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.List;

//@Slf4j
public record OrderReceivedEmailData(

        String customerName,

        String customerEmail,

        String customerPhone,

        String orderNumber,

        OrderStatus orderStatus,

        List<OrderItemEmailData> items,

        OrderAddressEmailData shippingAddress,

        BigDecimal subtotal,

        BigDecimal shippingAmount,

        BigDecimal discountAmount,

        BigDecimal totalAmount,

        String currency

) {

    public OrderReceivedEmailData {
        //log.info("Inside OrderReceivedEmailData record compact constructor");
        items = List.copyOf(items);
    }
    //This is a compact record constructor.
    //
    //It creates an unmodifiable list containing the supplied items, preventing the record's item collection from being modified later.
    //
    //This will become particularly useful when we introduce asynchronous email processing.
    // We don't want another thread modifying the order item data while an email is being generated.
}