package com.acme.cart.client;

import java.math.BigDecimal;

/** Payload sent to order-service POST /api/v1/orders. */
public record CreateOrderRequest(Long customerId, Long productId, Integer quantity, BigDecimal totalAmount) {
}
