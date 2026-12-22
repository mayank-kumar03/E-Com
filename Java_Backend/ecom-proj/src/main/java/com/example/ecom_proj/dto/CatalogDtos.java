package com.example.ecom_proj.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record CategoryResponse(Long id, String name, String slug, Long parentId) {
    }

    public record CategoryRequest(@NotBlank @Size(max = 120) String name,
                                  @NotNull @Size(max = 140) @Pattern(regexp = "[a-z0-9]+(-[a-z0-9]+)*") String slug,
                                  Long parentId) {
    }

    public record VariantResponse(Long id, String sku, String name, BigDecimal price, String currency,
                                  boolean defaultVariant, boolean active, int availableQuantity, long version) {
    }

    public record ProductResponse(Long id, String name, String description, String brand, CategoryResponse category,
                                  LocalDate releaseDate, boolean active, List<VariantResponse> variants,
                                  long version) {
    }

    public record CreateProductRequest(@NotBlank @Size(max = 200) String name,
                                       @Size(max = 10_000) String description,
                                       @NotBlank @Size(max = 120) String brand,
                                       @NotNull Long categoryId,
                                       LocalDate releaseDate,
                                       @NotNull Boolean active,
                                       @NotEmpty @Size(max = 100) List<@Valid @NotNull CreateVariantRequest> variants) {
    }

    public record CreateVariantRequest(@NotNull @Size(max = 64) @Pattern(regexp = "[A-Za-z0-9._-]+") String sku,
                                       @NotBlank @Size(max = 120) String name,
                                       @NotNull @DecimalMin("0") @Digits(integer = 13, fraction = 4) BigDecimal price,
                                       @NotNull @Pattern(regexp = "[A-Z]{3}") String currency,
                                       @Min(0) int initialStock) {
    }

    /** @param version the version the editor saw; a stale one is refused */
    public record UpdateProductRequest(@NotBlank @Size(max = 200) String name,
                                       @Size(max = 10_000) String description,
                                       @NotBlank @Size(max = 120) String brand,
                                       @NotNull Long categoryId,
                                       LocalDate releaseDate,
                                       @NotNull Boolean active,
                                       @NotNull Long version) {
    }

    public record UpdateVariantRequest(@NotBlank @Size(max = 120) String name,
                                       @NotNull @DecimalMin("0") @Digits(integer = 13, fraction = 4) BigDecimal price,
                                       @NotNull @Pattern(regexp = "[A-Z]{3}") String currency,
                                       @NotNull Boolean active,
                                       @NotNull Long version) {
    }

    /** @param delta units to add, or to remove when negative */
    public record StockAdjustmentRequest(@NotNull Integer delta) {
    }

    public record StockResponse(Long variantId, int quantity) {
    }

    /**
     * Shape of the original {@code GET /api/products} and {@code GET /api/product/{id}}. The last three fields are
     * additions: Product.jsx reads those names, and without them it shows every product as out of stock.
     */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record LegacyProductResponse(Long id, String name, String desc, String brand, BigDecimal price,
                                        String category,
                                        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
                                        LocalDate releaseDate,
                                        boolean available, int quantity,
                                        String description, boolean productAvailable, int stockQuantity) {
    }
}
