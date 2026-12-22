package com.acme.cart.service;

import com.acme.cart.client.CreateOrderRequest;
import com.acme.cart.client.CustomerClient;
import com.acme.cart.client.CustomerDto;
import com.acme.cart.client.NotificationClient;
import com.acme.cart.client.OrderClient;
import com.acme.cart.client.OrderDto;
import com.acme.cart.client.ProductClient;
import com.acme.cart.client.ProductDto;
import com.acme.cart.client.SendNotificationRequest;
import com.acme.cart.domain.Cart;
import com.acme.cart.domain.CartItem;
import com.acme.cart.dto.AddCartItemRequest;
import com.acme.cart.dto.CartResponse;
import com.acme.cart.dto.CheckoutResponse;
import com.acme.cart.exception.InsufficientStockException;
import com.acme.cart.exception.ResourceNotFoundException;
import com.acme.cart.mapper.CartMapper;
import com.acme.cart.repository.CartRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CartService {

    private static final String ACTIVE = "ACTIVE";
    private static final String CHECKED_OUT = "CHECKED_OUT";

    private static final Logger log = LoggerFactory.getLogger(CartService.class);

    private final CartRepository cartRepository;
    private final ProductClient productClient;
    private final CustomerClient customerClient;
    private final OrderClient orderClient;
    private final NotificationClient notificationClient;
    private final CartMapper mapper;

    public CartService(CartRepository cartRepository, ProductClient productClient, CustomerClient customerClient,
                        OrderClient orderClient, NotificationClient notificationClient, CartMapper mapper) {
        this.cartRepository = cartRepository;
        this.productClient = productClient;
        this.customerClient = customerClient;
        this.orderClient = orderClient;
        this.notificationClient = notificationClient;
        this.mapper = mapper;
    }

    /**
     * Adds a product to the given customer's cart - every customer has exactly one ACTIVE cart,
     * created automatically on their first add. The customer is validated against
     * customer-service, and price/stock are validated against product-service (cart-service has
     * no direct DB access to either). Stock is only checked for availability here - it is NOT
     * reserved; reservation happens downstream in order-service at checkout.
     */
    @Transactional
    public CartResponse addItem(AddCartItemRequest request) {
        log.info("Adding productId={} quantity={} to customerId={}'s cart", request.productId(), request.quantity(), request.customerId());

        customerClient.getCustomer(request.customerId());
        ProductDto product = productClient.getProduct(request.productId());

        Cart cart = cartRepository.findByCustomerIdAndStatus(request.customerId(), ACTIVE)
                .orElseGet(() -> {
                    Cart newCart = new Cart();
                    newCart.setCustomerId(request.customerId());
                    return newCart;
                });

        CartItem existing = cart.getItems().stream()
                .filter(item -> item.getProductId().equals(request.productId()))
                .findFirst()
                .orElse(null);

        int newQuantity = (existing != null ? existing.getQuantity() : 0) + request.quantity();
        if (newQuantity > product.getQuantity()) {
            throw new InsufficientStockException(
                    "Insufficient stock for product id=" + product.getId() + ": requested " + newQuantity
                            + ", available " + product.getQuantity());
        }

        if (existing != null) {
            existing.setQuantity(newQuantity);
        } else {
            CartItem item = new CartItem();
            item.setProductId(product.getId());
            item.setQuantity(request.quantity());
            item.setPriceSnapshot(product.getPrice());
            cart.addItem(item);
        }

        Cart saved = cartRepository.save(cart);
        return mapper.toResponse(saved, productsById(saved));
    }

    /** The logged-in customer's own cart - only ever their items, never anyone else's. */
    @Transactional(readOnly = true)
    public CartResponse getCartByCustomer(Long customerId) {
        Cart cart = cartRepository.findByCustomerIdAndStatus(customerId, ACTIVE).orElse(null);
        if (cart == null) {
            return new CartResponse(null, customerId, ACTIVE, List.of(), BigDecimal.ZERO);
        }
        return mapper.toResponse(cart, productsById(cart));
    }

    @Transactional(readOnly = true)
    public List<CartResponse> getAllCarts() {
        return cartRepository.findAll().stream()
                .map(cart -> mapper.toResponse(cart, productsById(cart)))
                .toList();
    }

    /**
     * Checks out the customer's active cart: validates the customer (customer-service), places
     * one order per cart line item (order-service, which itself reserves stock via
     * product-service and sends its own per-order confirmation), sends a single cart-level
     * checkout summary (notification-service), then marks the cart CHECKED_OUT.
     */
    @Transactional
    public CheckoutResponse checkout(Long customerId) {
        Cart cart = cartRepository.findByCustomerIdAndStatus(customerId, ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("No active cart for customerId=" + customerId));
        if (cart.getItems().isEmpty()) {
            throw new ResourceNotFoundException("Cart for customerId=" + customerId + " has no items to check out");
        }

        CustomerDto customer = customerClient.getCustomer(customerId);

        List<Long> orderIds = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : cart.getItems()) {
            BigDecimal lineTotal = item.getPriceSnapshot().multiply(BigDecimal.valueOf(item.getQuantity()));
            OrderDto order = orderClient.createOrder(
                    new CreateOrderRequest(customerId, item.getProductId(), item.getQuantity(), lineTotal));
            orderIds.add(order.getId());
            total = total.add(lineTotal);
        }

        notificationClient.sendCheckoutConfirmation(new SendNotificationRequest(
                customer.getId(),
                customer.getEmail(),
                "Your cart #" + cart.getId() + " has been checked out",
                "Hi " + customer.getFullName() + ", your cart with " + cart.getItems().size()
                        + " item(s) totaling $" + total + " has been placed as " + orderIds.size() + " order(s)."
        ));

        cart.setStatus(CHECKED_OUT);
        cartRepository.save(cart);

        return new CheckoutResponse(cart.getId(), orderIds, total);
    }

    private Map<Long, ProductDto> productsById(Cart cart) {
        return cart.getItems().stream()
                .map(CartItem::getProductId)
                .distinct()
                .collect(Collectors.toMap(Function.identity(), productClient::getProduct));
    }
}
