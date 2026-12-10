package com.anantakala.backend.dto.email;

import com.anantakala.backend.enums.ProductType;

import java.math.BigDecimal;

public record OrderItemEmailData(

        String productName,
        String sku,
        ProductType productType,
        String sizeLabel,
        String frameFinish,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal

) {
}