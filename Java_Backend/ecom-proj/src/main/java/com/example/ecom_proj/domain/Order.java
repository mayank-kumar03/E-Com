package com.example.ecom_proj.domain;

import com.example.ecom_proj.exception.ApiException;
import com.example.ecom_proj.exception.ErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Items and total are fixed when the order is placed; only the status moves afterwards. */
@Entity
@Table(name = "orders")
public class Order extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_number", nullable = false, length = 32, updatable = false)
    private String orderNumber;

    @Column(name = "cart_id", nullable = false, updatable = false)
    private Long cartId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(nullable = false, length = 3, updatable = false)
    private String currency;

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal totalAmount;

    @Column(name = "customer_email", nullable = false, length = 254, updatable = false)
    private String customerEmail;

    @Column(name = "customer_phone", length = 30, updatable = false)
    private String customerPhone;

    @Embedded
    private ShippingAddress shippingAddress;

    @Version
    private long version;

    @OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<OrderItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<OrderStatusChange> history = new ArrayList<>();

    protected Order() {
    }

    public static Order place(String orderNumber, Long cartId, Money total, String customerEmail,
                              String customerPhone, ShippingAddress address, Instant now) {
        Order order = new Order();
        order.orderNumber = orderNumber;
        order.cartId = cartId;
        order.status = OrderStatus.PLACED;
        order.currency = total.currencyCode();
        order.totalAmount = total.amount();
        order.customerEmail = customerEmail;
        order.customerPhone = customerPhone;
        order.shippingAddress = address;
        order.history.add(new OrderStatusChange(order, null, OrderStatus.PLACED, "Order placed", "customer", now));
        return order;
    }

    public void addItem(ProductVariant variant, int quantity, Instant now) {
        items.add(new OrderItem(this, variant, quantity, now));
    }

    public void transitionTo(OrderStatus target, String reason, String actor, Instant now) {
        if (!status.canBecome(target)) {
            throw new ApiException(ErrorCode.ORDER_STATE_INVALID,
                    "Order " + orderNumber + " is " + status + " and cannot become " + target,
                    Map.of("currentStatus", status, "allowedStatuses", status.next()));
        }
        history.add(new OrderStatusChange(this, status, target, reason, actor, now));
        status = target;
    }

    public Map<Long, Integer> quantitiesByVariant() {
        Map<Long, Integer> quantities = new TreeMap<>();
        items.forEach(item -> quantities.merge(item.getVariantId(), item.getQuantity(), Integer::sum));
        return quantities;
    }

    public Money getTotal() {
        return Money.of(totalAmount, currency);
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public ShippingAddress getShippingAddress() {
        return shippingAddress;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public List<OrderStatusChange> getHistory() {
        return Collections.unmodifiableList(history);
    }
}
