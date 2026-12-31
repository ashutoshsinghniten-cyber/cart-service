package com.acme.cart.client;

import com.acme.cart.contract.ContractConfig;
import com.acme.cart.contract.ProviderContract;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class NotificationClient {

    private static final Logger log = LoggerFactory.getLogger(NotificationClient.class);

    private final RestTemplate restTemplate;
    private final String baseUrl;

    private final ProviderContract contract;

    public NotificationClient(RestTemplate restTemplate,
                              @Value("${clients.notification-service.base-url}") String baseUrl,
                              @Qualifier("notificationServiceContract") ProviderContract contract) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
        this.contract = contract;
    }

    /** Checkout confirmations are best-effort: a notification failure must not fail the checkout. */
    public void sendCheckoutConfirmation(SendNotificationRequest request) {
        String url = baseUrl + "/api/v1/notifications/send";
        log.info("Calling notification-service: POST {} (customerId={})", url, request.customerId());
        try {
            restTemplate.postForEntity(url, request, Void.class);
            log.info("Checkout confirmation dispatched for customerId={}", request.customerId());
        } catch (HttpStatusCodeException ex) {
            if (contract.endpointRemoved(ContractConfig.SEND_NOTIFICATION)) {
                log.error("notification-service API changed: {} no longer exists (customerId={})",
                        ContractConfig.SEND_NOTIFICATION, request.customerId());
            } else {
                log.error("notification-service rejected checkout confirmation for customerId={}: {} {}",
                        request.customerId(), ex.getStatusCode().value(), ex.getResponseBodyAsString());
            }
        } catch (RestClientException ex) {
            log.error("Failed to dispatch checkout confirmation for customerId={}", request.customerId(), ex);
        }
    }
}
