package com.example.ecom_proj.controller;

import com.example.ecom_proj.dto.CatalogDtos.LegacyProductResponse;
import com.example.ecom_proj.dto.PageResponse;
import com.example.ecom_proj.service.CatalogService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The two endpoints the existing React client calls, unchanged in path and shape. New clients use /api/v1. */
@RestController
@RequestMapping("/api")
public class LegacyProductController {

    private final CatalogService catalog;

    public LegacyProductController(CatalogService catalog) {
        this.catalog = catalog;
    }

    /** Still a bare array, now capped at 100; X-Total-Count says whether there is more. */
    @GetMapping("/products")
    public ResponseEntity<List<LegacyProductResponse>> getAllProducts(
            @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
            @RequestParam(defaultValue = "100") @Min(1) @Max(100) int size) {
        PageResponse<LegacyProductResponse> found = catalog.searchLegacy(page, size);
        return ResponseEntity.ok().header("X-Total-Count", Long.toString(found.totalItems())).body(found.items());
    }

    @GetMapping("/product/{id}")
    public LegacyProductResponse getProduct(@PathVariable long id) {
        return catalog.getLegacy(id);
    }
}
