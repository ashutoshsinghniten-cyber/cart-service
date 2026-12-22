package com.acme.cart.dto;

import java.math.BigDecimal;
import java.util.List;

public record CheckoutResponse(
        Long cartId,
        List<Long> orderIds,
        BigDecimal total
) {
}
