package com.acme.cart.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Local view of the order-service response contract (API v1).
 * NOTE: these field names must match the JSON returned by order-service.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class OrderDto {

    private Long id;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
}
