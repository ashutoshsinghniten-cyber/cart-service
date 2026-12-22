package com.acme.cart.mapper;

import com.acme.cart.client.ProductDto;
import com.acme.cart.domain.Cart;
import com.acme.cart.domain.CartItem;
import com.acme.cart.dto.CartItemResponse;
import com.acme.cart.dto.CartResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class CartMapper {

    public CartResponse toResponse(Cart cart, Map<Long, ProductDto> productsById) {
        var items = cart.getItems().stream()
                .map(item -> toItemResponse(item, productsById.get(item.getProductId())))
                .toList();
        BigDecimal total = items.stream()
                .map(CartItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(cart.getId(), cart.getCustomerId(), cart.getStatus(), items, total);
    }

    private CartItemResponse toItemResponse(CartItem item, ProductDto product) {
        BigDecimal lineTotal = item.getPriceSnapshot().multiply(BigDecimal.valueOf(item.getQuantity()));
        String productName = product != null ? product.getName() : null;
        return new CartItemResponse(item.getProductId(), productName, item.getQuantity(), item.getPriceSnapshot(), lineTotal);
    }
}
