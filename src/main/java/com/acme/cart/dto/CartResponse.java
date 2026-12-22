package com.acme.cart.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(
        Long cartId,
        Long customerId,
        String status,
        List<CartItemResponse> items,
        BigDecimal total
) {
}
