package com.example.ecom_proj.domain;

import com.example.ecom_proj.exception.ApiException;
import com.example.ecom_proj.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static com.example.ecom_proj.domain.OrderStatus.CANCELLED;
import static com.example.ecom_proj.domain.OrderStatus.DELIVERED;
import static com.example.ecom_proj.domain.OrderStatus.PACKED;
import static com.example.ecom_proj.domain.OrderStatus.PLACED;
import static com.example.ecom_proj.domain.OrderStatus.SHIPPED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderStateMachineTest {

    private static final Instant NOW = Instant.parse("2026-01-15T12:00:00Z");

    @Test
    void allowsExactlyTheDocumentedTransitions() {
        Map<OrderStatus, Set<OrderStatus>> allowed = Map.of(
                PLACED, Set.of(PACKED, CANCELLED),
                PACKED, Set.of(SHIPPED, CANCELLED),
                SHIPPED, Set.of(DELIVERED));
        for (OrderStatus from : OrderStatus.values()) {
            for (OrderStatus to : OrderStatus.values()) {
                assertEquals(allowed.getOrDefault(from, Set.of()).contains(to), from.canBecome(to), from + " -> " + to);
            }
        }
    }

    @Test
    void recordsWhoChangedWhat() {
        Order order = order();
        order.transitionTo(PACKED, "Box 7", "admin", NOW.plusSeconds(10));
        OrderStatusChange last = order.getHistory().get(1);
        assertEquals(PLACED, last.getFromStatus());
        assertEquals(PACKED, last.getToStatus());
        assertEquals("admin", last.getChangedBy());
    }

    @Test
    void refusesAnInvalidChangeAndLeavesTheOrderAlone() {
        Order order = order();
        ApiException error = assertThrows(ApiException.class, () -> order.transitionTo(DELIVERED, null, "admin", NOW));
        assertEquals(ErrorCode.ORDER_STATE_INVALID, error.code());
        assertEquals(PLACED, order.getStatus());
        assertEquals(1, order.getHistory().size());
    }

    private static Order order() {
        ShippingAddress address = new ShippingAddress("A", "1 Street", null, "Town", null, "12345", "IN");
        return Order.place("ORD-TEST", 1L, Money.of("10", "USD"), "a@example.com", null, address, NOW);
    }
}
