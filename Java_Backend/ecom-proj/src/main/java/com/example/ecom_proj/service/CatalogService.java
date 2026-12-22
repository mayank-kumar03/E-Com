package com.example.ecom_proj.service;

import com.example.ecom_proj.domain.Category;
import com.example.ecom_proj.domain.Product;
import com.example.ecom_proj.domain.ProductVariant;
import com.example.ecom_proj.dto.CatalogDtos.CategoryResponse;
import com.example.ecom_proj.dto.CatalogDtos.LegacyProductResponse;
import com.example.ecom_proj.dto.CatalogDtos.ProductResponse;
import com.example.ecom_proj.dto.PageResponse;
import com.example.ecom_proj.exception.ApiException;
import com.example.ecom_proj.exception.ErrorCode;
import com.example.ecom_proj.mapper.CatalogMapper;
import com.example.ecom_proj.repository.CategoryRepository;
import com.example.ecom_proj.repository.ProductFilter;
import com.example.ecom_proj.repository.ProductRepository;
import com.example.ecom_proj.repository.ProductSpecifications;
import com.example.ecom_proj.repository.ProductVariantRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Public, read-only view of the catalog. */
@Service
@Transactional(readOnly = true)
public class CatalogService {

    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final CategoryRepository categories;
    private final InventoryService inventory;

    public CatalogService(ProductRepository products, ProductVariantRepository variants,
                          CategoryRepository categories, InventoryService inventory) {
        this.products = products;
        this.variants = variants;
        this.categories = categories;
        this.inventory = inventory;
    }

    /** Four queries per page (products, count, variants, stock), however many products are on it. */
    public PageResponse<ProductResponse> search(ProductFilter filter, int page, int size) {
        Page<Product> found = products.findAll(ProductSpecifications.matching(filter), PageRequest.of(page, size));
        Map<Long, List<ProductVariant>> byProduct = variants
                .findByProductIdInOrderById(found.map(Product::getId).getContent()).stream()
                .filter(ProductVariant::isActive)
                .collect(Collectors.groupingBy(variant -> variant.getProduct().getId()));
        Map<Long, Integer> available = inventory.availability(byProduct.values().stream()
                .flatMap(List::stream).map(ProductVariant::getId).toList());
        return PageResponse.of(found, product ->
                CatalogMapper.toResponse(product, byProduct.getOrDefault(product.getId(), List.of()), available));
    }

    public ProductResponse get(long productId) {
        Product product = products.findByIdAndDeletedAtIsNull(productId).filter(Product::isActive)
                .orElseThrow(() -> new ApiException(ErrorCode.PRODUCT_NOT_FOUND, "Product " + productId + " not found"));
        List<ProductVariant> active = product.getVariants().stream().filter(ProductVariant::isActive).toList();
        return CatalogMapper.toResponse(product, active,
                inventory.availability(active.stream().map(ProductVariant::getId).toList()));
    }

    public List<CategoryResponse> listCategories() {
        return categories.findTop500ByOrderByNameAsc().stream().map(CatalogMapper::toResponse).toList();
    }

    public PageResponse<LegacyProductResponse> searchLegacy(int page, int size) {
        PageResponse<ProductResponse> found = search(ProductFilter.all(), page, size);
        return new PageResponse<>(found.items().stream().map(CatalogMapper::toLegacy).toList(),
                found.page(), found.size(), found.totalItems(), found.totalPages());
    }

    public LegacyProductResponse getLegacy(long productId) {
        return CatalogMapper.toLegacy(get(productId));
    }
}
