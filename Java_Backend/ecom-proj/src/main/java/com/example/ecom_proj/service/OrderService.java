package com.example.ecom_proj.service;

import com.example.ecom_proj.config.AppProperties;
import com.example.ecom_proj.domain.Cart;
import com.example.ecom_proj.domain.CartItem;
import com.example.ecom_proj.domain.CartStatus;
import com.example.ecom_proj.domain.Money;
import com.example.ecom_proj.domain.Order;
import com.example.ecom_proj.domain.OrderStatus;
import com.example.ecom_proj.domain.ProductVariant;
import com.example.ecom_proj.dto.OrderDtos.OrderResponse;
import com.example.ecom_proj.dto.OrderDtos.OrderSummaryResponse;
import com.example.ecom_proj.dto.OrderDtos.PlaceOrderRequest;
import com.example.ecom_proj.dto.PageResponse;
import com.example.ecom_proj.exception.ApiException;
import com.example.ecom_proj.exception.ErrorCode;
import com.example.ecom_proj.mapper.OrderMapper;
import com.example.ecom_proj.repository.CartRepository;
import com.example.ecom_proj.repository.OrderRepository;
import com.example.ecom_proj.repository.ProductVariantRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Orders are placed without online payment. Placing one takes the stock; cancelling puts it back. */
@Service
@Transactional
public class OrderService {

    private static final String CUSTOMER = "customer";
    private static final String ADMIN = "admin";

    private final OrderRepository orders;
    private final CartRepository carts;
    private final ProductVariantRepository variants;
    private final InventoryService inventory;
    private final AppProperties properties;
    private final Clock clock;

    public OrderService(OrderRepository orders, CartRepository carts, ProductVariantRepository variants,
                        InventoryService inventory, AppProperties properties, Clock clock) {
        this.orders = orders;
        this.carts = carts;
        this.variants = variants;
        this.inventory = inventory;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Turns the cart into an order. Safe to repeat: the cart row is locked, and a cart that was already ordered
     * returns its order instead of creating a second one.
     */
    public OrderResponse place(String cartToken, PlaceOrderRequest request) {
        Cart cart = carts.lockByTokenHash(SecureTokens.sha256(cartToken))
                .orElseThrow(() -> new ApiException(ErrorCode.CART_NOT_FOUND, "Cart not found"));
        if (cart.getStatus() == CartStatus.ORDERED) {
            return OrderMapper.toResponse(orders.findByCartId(cart.getId()).orElseThrow(OrderService::notFound));
        }
        if (cart.getItems().isEmpty()) {
            throw new ApiException(ErrorCode.CART_EMPTY, "Your cart is empty");
        }
        Map<Long, ProductVariant> byId = loadPurchasable(cart);
        Money total = Money.zero(properties.currency());
        Map<Long, Integer> quantities = new TreeMap<>();
        for (CartItem item : cart.getItems()) {
            total = total.plus(byId.get(item.getVariantId()).getPrice().times(item.getQuantity()));
            quantities.put(item.getVariantId(), item.getQuantity());
        }
        if (request.expectedTotal() != null && total.amount().compareTo(request.expectedTotal()) != 0) {
            throw new ApiException(ErrorCode.PRICE_CHANGED, "The total is now " + total,
                    Map.of("currentTotal", total.amount(), "currency", total.currencyCode()));
        }
        inventory.take(quantities);

        Instant now = clock.instant();
        Order order = Order.place(SecureTokens.newOrderNumber(), cart.getId(), total, request.email().trim(),
                request.phone(), OrderMapper.toDomain(request.shippingAddress()), now);
        cart.getItems().forEach(item -> order.addItem(byId.get(item.getVariantId()), item.getQuantity(), now));
        orders.saveAndFlush(order);
        cart.markOrdered();
        return OrderMapper.toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(String orderNumber) {
        return OrderMapper.toResponse(orders.findByOrderNumber(orderNumber).orElseThrow(OrderService::notFound));
    }

    /** Customers can cancel until the order is packed. */
    public OrderResponse cancelByCustomer(String orderNumber, String reason) {
        Order order = lock(orderNumber);
        if (order.getStatus() != OrderStatus.PLACED) {
            throw new ApiException(ErrorCode.ORDER_STATE_INVALID,
                    "Order " + orderNumber + " is " + order.getStatus() + " and can no longer be cancelled",
                    Map.of("currentStatus", order.getStatus()));
        }
        return change(order, OrderStatus.CANCELLED, reason, CUSTOMER);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> list(OrderStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<Order> found = status == null ? orders.findAll(pageable) : orders.findByStatus(status, pageable);
        return PageResponse.of(found, OrderMapper::toSummary);
    }

    public OrderResponse changeStatus(String orderNumber, OrderStatus target, String reason) {
        return change(lock(orderNumber), target, reason, ADMIN);
    }

    private OrderResponse change(Order order, OrderStatus target, String reason, String actor) {
        order.transitionTo(target, reason, actor, clock.instant());
        if (target == OrderStatus.CANCELLED) {
            inventory.putBack(order.quantitiesByVariant());
        }
        return OrderMapper.toResponse(order);
    }

    private Map<Long, ProductVariant> loadPurchasable(Cart cart) {
        List<Long> ids = cart.getItems().stream().map(CartItem::getVariantId).toList();
        Map<Long, ProductVariant> byId = variants.findAllWithProduct(ids).stream()
                .collect(Collectors.toMap(ProductVariant::getId, Function.identity()));
        List<Long> unavailable = ids.stream().filter(id -> !byId.get(id).isPurchasable()).toList();
        if (!unavailable.isEmpty()) {
            throw new ApiException(ErrorCode.ITEM_UNAVAILABLE, "Some items are no longer sold; remove them first",
                    Map.of("variantIds", unavailable));
        }
        return byId;
    }

    private Order lock(String orderNumber) {
        return orders.lockByOrderNumber(orderNumber).orElseThrow(OrderService::notFound);
    }

    private static ApiException notFound() {
        return new ApiException(ErrorCode.ORDER_NOT_FOUND, "Order not found");
    }
}
