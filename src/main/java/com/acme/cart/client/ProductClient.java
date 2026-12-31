package com.acme.cart.client;

import com.acme.cart.contract.ContractConfig;
import com.acme.cart.contract.ProviderContract;
import com.acme.cart.exception.DownstreamServiceException;
import com.acme.cart.exception.ResourceNotFoundException;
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
public class ProductClient {

    private static final Logger log = LoggerFactory.getLogger(ProductClient.class);

    private final RestTemplate restTemplate;
    private final String baseUrl;

    private final ProviderContract contract;

    public ProductClient(RestTemplate restTemplate,
                         @Value("${clients.product-service.base-url}") String baseUrl,
                         @Qualifier("productServiceContract") ProviderContract contract) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
        this.contract = contract;
    }

    public ProductDto getProduct(Long productId) {
        String url = baseUrl + "/api/v1/products/" + productId;
        log.info("Calling product-service: GET {}", url);
        try {
            ProductDto product = restTemplate.getForObject(url, ProductDto.class);
            if (product == null) {
                throw new DownstreamServiceException("product-service returned empty body for id=" + productId);
            }
            return product;
        } catch (HttpStatusCodeException ex) {
            if (contract.endpointRemoved(ContractConfig.PRODUCT_BY_ID)) {
                log.error("product-service API changed: {} no longer exists", ContractConfig.PRODUCT_BY_ID);
                throw new DownstreamServiceException("product-service API changed: "
                        + ContractConfig.PRODUCT_BY_ID + " no longer exists", ex);
            }
            if (ex.getStatusCode().value() == 404) {
                log.warn("product-service reported product id={} not found", productId);
                throw new ResourceNotFoundException("Product not found: " + productId);
            }
            log.error("product-service call failed for id={}", productId, ex);
            throw new DownstreamServiceException("product-service call failed", ex);
        } catch (ResourceAccessException ex) {
            log.error("product-service unreachable or timed out for id={}", productId, ex);
            throw new DownstreamServiceException("product-service is unavailable", ex);
        } catch (RestClientException ex) {
            log.error("product-service call failed for id={}", productId, ex);
            throw new DownstreamServiceException("product-service call failed", ex);
        }
    }
}
