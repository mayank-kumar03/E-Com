package com.example.ecom_proj.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public final class CartDtos {

    private CartDtos() {
    }

    public enum LineIssue {
        /** Withdrawn from sale. Remove it before ordering. */
        UNAVAILABLE,
        INSUFFICIENT_STOCK
    }

    /** @param cartToken shown once; send it as X-Cart-Token */
    public record NewCartResponse(String cartToken) {
    }

    public record AddItemRequest(@NotNull Long variantId, @Min(1) @Max(1000) int quantity) {
    }

    public record SetQuantityRequest(@Min(1) @Max(1000) int quantity) {
    }

    public record CartLineResponse(Long variantId, Long productId, String sku, String productName, String variantName,
                                   BigDecimal unitPrice, int quantity, BigDecimal lineTotal, int availableQuantity,
                                   LineIssue issue) {
    }

    /** At current prices. Lines that are no longer sold are listed but not counted. */
    public record CartResponse(List<CartLineResponse> items, String currency, BigDecimal total) {
    }
}
