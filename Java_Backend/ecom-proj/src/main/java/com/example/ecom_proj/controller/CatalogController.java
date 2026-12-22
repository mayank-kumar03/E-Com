package com.example.ecom_proj.controller;

import com.example.ecom_proj.dto.CatalogDtos.CategoryResponse;
import com.example.ecom_proj.dto.CatalogDtos.ProductResponse;
import com.example.ecom_proj.dto.PageResponse;
import com.example.ecom_proj.repository.ProductFilter;
import com.example.ecom_proj.repository.ProductSort;
import com.example.ecom_proj.service.CatalogService;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/products")
    public PageResponse<ProductResponse> search(
            @RequestParam(required = false) @Size(max = 100) String q,
            @RequestParam(required = false) @Size(max = 140) String category,
            @RequestParam(required = false) @Size(max = 120) String brand,
            @RequestParam(required = false) @DecimalMin("0") BigDecimal minPrice,
            @RequestParam(required = false) @DecimalMin("0") BigDecimal maxPrice,
            @RequestParam(required = false) Boolean inStock,
            @RequestParam(defaultValue = "ID") ProductSort sort,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return catalog.search(new ProductFilter(q, category, brand, minPrice, maxPrice, inStock, sort), page, size);
    }

    @GetMapping("/products/{id}")
    public ProductResponse get(@PathVariable long id) {
        return catalog.get(id);
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return catalog.listCategories();
    }
}
