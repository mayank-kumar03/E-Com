package com.example.ecom_proj.dto;

import com.example.ecom_proj.domain.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record AddressDto(@NotBlank @Size(max = 120) String name,
                             @NotBlank @Size(max = 200) String line1,
                             @Size(max = 200) String line2,
                             @NotBlank @Size(max = 120) String city,
                             @Size(max = 40) String region,
                             @NotBlank @Size(max = 20) String postalCode,
                             @NotNull @Pattern(regexp = "[A-Z]{2}") String country) {
    }

    /** @param expectedTotal optional: the total shown to the shopper; if prices moved, the order is refused */
    public record PlaceOrderRequest(@NotBlank @Email @Size(max = 254) String email,
                                    @Size(max = 30) String phone,
                                    @NotNull @Valid AddressDto shippingAddress,
                                    BigDecimal expectedTotal) {
    }

    public record OrderItemResponse(Long variantId, String sku, String productName, String variantName,
                                    BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
    }

    public record StatusChangeResponse(OrderStatus from, OrderStatus to, String reason, String changedBy, Instant at) {
    }

    public record OrderResponse(String orderNumber, OrderStatus status, BigDecimal total, String currency,
                                String email, String phone, AddressDto shippingAddress,
                                List<OrderItemResponse> items, List<StatusChangeResponse> history, Instant placedAt) {
    }

    public record OrderSummaryResponse(String orderNumber, OrderStatus status, BigDecimal total, String currency,
                                       String email, Instant placedAt) {
    }

    public record CancelRequest(@NotBlank @Size(max = 300) String reason) {
    }

    public record ChangeStatusRequest(@NotNull OrderStatus status, @Size(max = 300) String reason) {
    }
}
