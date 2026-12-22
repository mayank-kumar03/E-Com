package com.example.ecom_proj.mapper;

import com.example.ecom_proj.domain.Category;
import com.example.ecom_proj.domain.Inventory;
import com.example.ecom_proj.domain.Product;
import com.example.ecom_proj.domain.ProductVariant;
import com.example.ecom_proj.dto.CatalogDtos.CategoryResponse;
import com.example.ecom_proj.dto.CatalogDtos.LegacyProductResponse;
import com.example.ecom_proj.dto.CatalogDtos.ProductResponse;
import com.example.ecom_proj.dto.CatalogDtos.StockResponse;
import com.example.ecom_proj.dto.CatalogDtos.VariantResponse;

import java.util.List;
import java.util.Map;

public final class CatalogMapper {

    private CatalogMapper() {
    }

    public static CategoryResponse toResponse(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getSlug(), category.getParentId());
    }

    /** @param available sellable units by variant id; variants not listed count as zero */
    public static ProductResponse toResponse(Product product, List<ProductVariant> variants,
                                             Map<Long, Integer> available) {
        return new ProductResponse(product.getId(), product.getName(), product.getDescription(), product.getBrand(),
                toResponse(product.getCategory()), product.getReleaseDate(), product.isActive(),
                variants.stream().map(variant -> toResponse(variant, available.getOrDefault(variant.getId(), 0)))
                        .toList(),
                product.getVersion());
    }

    public static VariantResponse toResponse(ProductVariant variant, int available) {
        return new VariantResponse(variant.getId(), variant.getSku(), variant.getName(), variant.getPrice().amount(),
                variant.getPrice().currencyCode(), variant.isDefaultVariant(), variant.isActive(), available,
                variant.getVersion());
    }

    public static LegacyProductResponse toLegacy(ProductResponse product) {
        VariantResponse listed = product.variants().stream().filter(VariantResponse::defaultVariant).findFirst()
                .orElseThrow(() -> new IllegalStateException("Product " + product.id() + " has no default variant"));
        int quantity = product.variants().stream().filter(VariantResponse::active)
                .mapToInt(VariantResponse::availableQuantity).sum();
        boolean available = product.active() && quantity > 0;
        return new LegacyProductResponse(product.id(), product.name(), product.description(), product.brand(),
                listed.price(), product.category().name(), product.releaseDate(), available, quantity,
                product.description(), available, quantity);
    }

    public static StockResponse toResponse(Inventory inventory) {
        return new StockResponse(inventory.getVariantId(), inventory.getQuantity());
    }
}
