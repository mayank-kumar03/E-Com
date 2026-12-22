package com.example.ecom_proj.controller;

import com.example.ecom_proj.config.WebConfig;
import com.example.ecom_proj.dto.CatalogDtos.CategoryRequest;
import com.example.ecom_proj.dto.CatalogDtos.CategoryResponse;
import com.example.ecom_proj.dto.CatalogDtos.CreateProductRequest;
import com.example.ecom_proj.dto.CatalogDtos.CreateVariantRequest;
import com.example.ecom_proj.dto.CatalogDtos.ProductResponse;
import com.example.ecom_proj.dto.CatalogDtos.StockAdjustmentRequest;
import com.example.ecom_proj.dto.CatalogDtos.StockResponse;
import com.example.ecom_proj.dto.CatalogDtos.UpdateProductRequest;
import com.example.ecom_proj.dto.CatalogDtos.UpdateVariantRequest;
import com.example.ecom_proj.dto.CatalogDtos.VariantResponse;
import com.example.ecom_proj.service.CatalogAdminService;
import com.example.ecom_proj.service.InventoryService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@SecurityRequirement(name = WebConfig.ADMIN_KEY)
@RequestMapping("/api/v1/admin")
public class AdminCatalogController {

    private final CatalogAdminService catalog;
    private final InventoryService inventory;

    public AdminCatalogController(CatalogAdminService catalog, InventoryService inventory) {
        this.catalog = catalog;
        this.inventory = inventory;
    }

    @GetMapping("/products/{id}")
    public ProductResponse getProduct(@PathVariable long id) {
        return catalog.get(id);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(@Valid @RequestBody CreateProductRequest request) {
        return catalog.createProduct(request);
    }

    @PutMapping("/products/{id}")
    public ProductResponse updateProduct(@PathVariable long id, @Valid @RequestBody UpdateProductRequest request) {
        return catalog.updateProduct(id, request);
    }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(@PathVariable long id) {
        catalog.deleteProduct(id);
    }

    @PostMapping("/products/{id}/variants")
    @ResponseStatus(HttpStatus.CREATED)
    public VariantResponse addVariant(@PathVariable long id, @Valid @RequestBody CreateVariantRequest request) {
        return catalog.addVariant(id, request);
    }

    @PutMapping("/variants/{id}")
    public VariantResponse updateVariant(@PathVariable long id, @Valid @RequestBody UpdateVariantRequest request) {
        return catalog.updateVariant(id, request);
    }

    @PostMapping("/variants/{id}/stock-adjustments")
    public StockResponse adjustStock(@PathVariable long id, @Valid @RequestBody StockAdjustmentRequest request) {
        return inventory.adjust(id, request.delta());
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CategoryRequest request) {
        return catalog.createCategory(request);
    }

    @PutMapping("/categories/{id}")
    public CategoryResponse updateCategory(@PathVariable long id, @Valid @RequestBody CategoryRequest request) {
        return catalog.updateCategory(id, request);
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable long id) {
        catalog.deleteCategory(id);
    }
}
