package com.acme.cart.client;

import com.acme.cart.contract.ContractConfig;
import com.acme.cart.contract.ProviderContract;
import com.acme.cart.exception.DownstreamServiceException;
import com.acme.cart.exception.InsufficientStockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class OrderClient {

    private static final Logger log = LoggerFactory.getLogger(OrderClient.class);

    private final RestTemplate restTemplate;
    private final String baseUrl;

    private final ProviderContract contract;

    public OrderClient(RestTemplate restTemplate,
                       @Value("${clients.order-service.base-url}") String baseUrl,
                       @Qualifier("orderServiceContract") ProviderContract contract) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
        this.contract = contract;
    }

    public OrderDto createOrder(CreateOrderRequest request) {
        String url = baseUrl + "/api/v1/orders";
        log.info("Calling order-service: POST {} (productId={}, quantity={})", url, request.productId(), request.quantity());
        try {
            OrderDto order = restTemplate.postForObject(url, request, OrderDto.class);
            if (order == null) {
                throw new DownstreamServiceException("order-service returned empty body creating order for productId=" + request.productId());
            }
            return order;
        } catch (HttpStatusCodeException ex) {
            if (contract.endpointRemoved(ContractConfig.CREATE_ORDER)) {
                log.error("order-service API changed: {} no longer exists", ContractConfig.CREATE_ORDER);
                throw new DownstreamServiceException("order-service API changed: "
                        + ContractConfig.CREATE_ORDER + " no longer exists", ex);
            }
            if (ex.getStatusCode().value() == 422) {
                log.warn("order-service rejected order for productId={}: {}", request.productId(), ex.getResponseBodyAsString());
                throw new InsufficientStockException("order-service could not place order for productId="
                        + request.productId() + ": " + ex.getResponseBodyAsString());
            }
            log.error("order-service call failed for productId={}: {}", request.productId(), ex.getResponseBodyAsString(), ex);
            throw new DownstreamServiceException("order-service rejected the order ("
                    + ex.getStatusCode().value() + "): " + ex.getResponseBodyAsString(), ex);
        } catch (ResourceAccessException ex) {
            log.error("order-service unreachable or timed out for productId={}", request.productId(), ex);
            throw new DownstreamServiceException("order-service is unavailable", ex);
        } catch (RestClientException ex) {
            log.error("order-service call failed for productId={}", request.productId(), ex);
            throw new DownstreamServiceException("order-service call failed", ex);
        }
    }
}
