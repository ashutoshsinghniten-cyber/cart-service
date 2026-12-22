package com.acme.cart.dto;

import java.math.BigDecimal;

public record CartItemResponse(
        Long productId,
        String productName,
        Integer quantity,
        BigDecimal priceSnapshot,
        BigDecimal lineTotal
) {
}
