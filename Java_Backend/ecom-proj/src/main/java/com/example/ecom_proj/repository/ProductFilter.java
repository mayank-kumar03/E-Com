package com.example.ecom_proj.repository;

import java.math.BigDecimal;

/** Every criterion is optional except the sort. {@code category} is a slug, {@code q} searches name and brand. */
public record ProductFilter(String q, String category, String brand, BigDecimal minPrice, BigDecimal maxPrice,
                            Boolean inStock, ProductSort sort) {

    public static ProductFilter all() {
        return new ProductFilter(null, null, null, null, null, null, ProductSort.ID);
    }
}
