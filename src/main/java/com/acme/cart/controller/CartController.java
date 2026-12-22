package com.acme.cart.controller;

import com.acme.cart.dto.AddCartItemRequest;
import com.acme.cart.dto.CartResponse;
import com.acme.cart.dto.CheckoutRequest;
import com.acme.cart.dto.CheckoutResponse;
import com.acme.cart.service.CartService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/carts")
public class CartController {

    private static final Logger log = LoggerFactory.getLogger(CartController.class);

    private final CartService service;

    public CartController(CartService service) {
        this.service = service;
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    public CartResponse addItem(@Valid @RequestBody AddCartItemRequest request) {
        log.info("POST /api/v1/carts/items (customerId={})", request.customerId());
        return service.addItem(request);
    }

    @GetMapping("/customer/{customerId}")
    public CartResponse getCartByCustomer(@PathVariable Long customerId) {
        log.info("GET /api/v1/carts/customer/{}", customerId);
        return service.getCartByCustomer(customerId);
    }

    @GetMapping
    public List<CartResponse> getAllCarts() {
        log.info("GET /api/v1/carts");
        return service.getAllCarts();
    }

    @PostMapping("/checkout")
    public CheckoutResponse checkout(@Valid @RequestBody CheckoutRequest request) {
        log.info("POST /api/v1/carts/checkout (customerId={})", request.customerId());
        return service.checkout(request.customerId());
    }
}
