package com.acme.cart.contract;

import com.acme.cart.contract.ProviderContract.Expectation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.Set;

/**
 * Everything cart-service relies on from other services. Keep in step with the clients:
 * CustomerClient reads id, fullName, email; ProductClient reads id, name, price, quantity;
 * OrderClient sends CreateOrderRequest and reads id; NotificationClient sends SendNotificationRequest.
 * Health keys: customerServiceContract, productServiceContract, orderServiceContract, notificationServiceContract.
 */
@Configuration
public class ContractConfig {

    public static final String CUSTOMER_BY_ID = "GET /api/v1/customers/{id}";
    public static final String PRODUCT_BY_ID = "GET /api/v1/products/{id}";
    public static final String CREATE_ORDER = "POST /api/v1/orders";
    public static final String SEND_NOTIFICATION = "POST /api/v1/notifications/send";

    @Bean
    public ProviderContract customerServiceContract(RestTemplate restTemplate,
                                                    @Value("${clients.customer-service.base-url}") String baseUrl) {
        return new ProviderContract("customer-service", baseUrl, restTemplate, Map.of(
                CUSTOMER_BY_ID, Expectation.reads("id", "fullName", "email")));
    }

    @Bean
    public ProviderContract productServiceContract(RestTemplate restTemplate,
                                                   @Value("${clients.product-service.base-url}") String baseUrl) {
        return new ProviderContract("product-service", baseUrl, restTemplate, Map.of(
                PRODUCT_BY_ID, Expectation.reads("id", "name", "price", "quantity")));
    }

    @Bean
    public ProviderContract orderServiceContract(RestTemplate restTemplate,
                                                 @Value("${clients.order-service.base-url}") String baseUrl) {
        return new ProviderContract("order-service", baseUrl, restTemplate, Map.of(
                CREATE_ORDER, new Expectation(
                        Set.of("customerId", "productId", "quantity", "totalAmount"),
                        Set.of("id"))));
    }

    @Bean
    public ProviderContract notificationServiceContract(RestTemplate restTemplate,
                                                        @Value("${clients.notification-service.base-url}") String baseUrl) {
        return new ProviderContract("notification-service", baseUrl, restTemplate, Map.of(
                SEND_NOTIFICATION, Expectation.sends("customerId", "email", "subject", "body")));
    }
}
