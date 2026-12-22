package com.example.ecom_proj.mapper;

import com.example.ecom_proj.domain.Money;
import com.example.ecom_proj.domain.Order;
import com.example.ecom_proj.domain.ShippingAddress;
import com.example.ecom_proj.dto.OrderDtos.AddressDto;
import com.example.ecom_proj.dto.OrderDtos.OrderItemResponse;
import com.example.ecom_proj.dto.OrderDtos.OrderResponse;
import com.example.ecom_proj.dto.OrderDtos.OrderSummaryResponse;
import com.example.ecom_proj.dto.OrderDtos.StatusChangeResponse;

import java.math.BigDecimal;

public final class OrderMapper {

    private OrderMapper() {
    }

    public static OrderResponse toResponse(Order order) {
        return new OrderResponse(order.getOrderNumber(), order.getStatus(), order.getTotal().amount(),
                order.getTotal().currencyCode(), order.getCustomerEmail(), order.getCustomerPhone(),
                toDto(order.getShippingAddress()),
                order.getItems().stream().map(item -> new OrderItemResponse(item.getVariantId(), item.getSku(),
                        item.getProductName(), item.getVariantName(), money(item.getUnitPrice(), order),
                        item.getQuantity(), money(item.getLineTotal(), order))).toList(),
                order.getHistory().stream().map(change -> new StatusChangeResponse(change.getFromStatus(),
                        change.getToStatus(), change.getReason(), change.getChangedBy(), change.getCreatedAt()))
                        .toList(),
                order.getCreatedAt());
    }

    public static OrderSummaryResponse toSummary(Order order) {
        return new OrderSummaryResponse(order.getOrderNumber(), order.getStatus(), order.getTotal().amount(),
                order.getTotal().currencyCode(), order.getCustomerEmail(), order.getCreatedAt());
    }

    public static ShippingAddress toDomain(AddressDto address) {
        return new ShippingAddress(address.name().trim(), address.line1().trim(), address.line2(),
                address.city().trim(), address.region(), address.postalCode().trim(), address.country());
    }

    private static AddressDto toDto(ShippingAddress address) {
        return new AddressDto(address.name(), address.line1(), address.line2(), address.city(), address.region(),
                address.postalCode(), address.country());
    }

    /** Drops the two extra decimals NUMERIC(19, 4) carries. */
    private static BigDecimal money(BigDecimal stored, Order order) {
        return Money.of(stored, order.getTotal().currencyCode()).amount();
    }
}
