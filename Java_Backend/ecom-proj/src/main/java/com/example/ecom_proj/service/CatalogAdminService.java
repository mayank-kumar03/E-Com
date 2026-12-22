package com.example.ecom_proj.service;

import com.example.ecom_proj.config.AppProperties;
import com.example.ecom_proj.domain.Category;
import com.example.ecom_proj.domain.Money;
import com.example.ecom_proj.domain.Product;
import com.example.ecom_proj.domain.ProductVariant;
import com.example.ecom_proj.dto.CatalogDtos.CategoryRequest;
import com.example.ecom_proj.dto.CatalogDtos.CategoryResponse;
import com.example.ecom_proj.dto.CatalogDtos.CreateProductRequest;
import com.example.ecom_proj.dto.CatalogDtos.CreateVariantRequest;
import com.example.ecom_proj.dto.CatalogDtos.ProductResponse;
import com.example.ecom_proj.dto.CatalogDtos.UpdateProductRequest;
import com.example.ecom_proj.dto.CatalogDtos.UpdateVariantRequest;
import com.example.ecom_proj.dto.CatalogDtos.VariantResponse;
import com.example.ecom_proj.exception.ApiException;
import com.example.ecom_proj.exception.ErrorCode;
import com.example.ecom_proj.mapper.CatalogMapper;
import com.example.ecom_proj.repository.CategoryRepository;
import com.example.ecom_proj.repository.ProductRepository;
import com.example.ecom_proj.repository.ProductVariantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Catalog maintenance, behind the admin key. Editors send the version they saw, so nobody overwrites somebody else's change. */
@Service
@Transactional
public class CatalogAdminService {

    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final CategoryRepository categories;
    private final InventoryService inventory;
    private final AppProperties properties;
    private final Clock clock;

    public CatalogAdminService(ProductRepository products, ProductVariantRepository variants,
                               CategoryRepository categories, InventoryService inventory, AppProperties properties,
                               Clock clock) {
        this.products = products;
        this.variants = variants;
        this.categories = categories;
        this.inventory = inventory;
        this.properties = properties;
        this.clock = clock;
    }

    /** Includes inactive products and variants. */
    @Transactional(readOnly = true)
    public ProductResponse get(long productId) {
        return toResponse(findProduct(productId));
    }

    public ProductResponse createProduct(CreateProductRequest request) {
        Product product = new Product(findCategory(request.categoryId()), request.name().trim(),
                request.description(), request.brand().trim(), request.releaseDate(), request.active());
        for (CreateVariantRequest variant : request.variants()) {
            product.addVariant(newSku(variant.sku()), variant.name().trim(), price(variant.price(), variant.currency()));
        }
        products.saveAndFlush(product);
        for (int i = 0; i < request.variants().size(); i++) {
            inventory.open(product.getVariants().get(i).getId(), request.variants().get(i).initialStock());
        }
        return toResponse(product);
    }

    public ProductResponse updateProduct(long productId, UpdateProductRequest request) {
        Product product = findProduct(productId);
        requireVersion(product.getVersion(), request.version());
        product.update(findCategory(request.categoryId()), request.name().trim(), request.description(),
                request.brand().trim(), request.releaseDate(), request.active());
        products.flush();
        return toResponse(product);
    }

    /** Hides the product for good. Its rows stay, because past orders point at them. */
    public void deleteProduct(long productId) {
        findProduct(productId).softDelete(clock.instant());
    }

    public VariantResponse addVariant(long productId, CreateVariantRequest request) {
        Product product = findProduct(productId);
        ProductVariant variant = product.addVariant(newSku(request.sku()), request.name().trim(),
                price(request.price(), request.currency()));
        variants.saveAndFlush(variant);
        inventory.open(variant.getId(), request.initialStock());
        return CatalogMapper.toResponse(variant, request.initialStock());
    }

    public VariantResponse updateVariant(long variantId, UpdateVariantRequest request) {
        ProductVariant variant = variants.findLiveById(variantId)
                .orElseThrow(() -> new ApiException(ErrorCode.VARIANT_NOT_FOUND, "Variant not found"));
        requireVersion(variant.getVersion(), request.version());
        if (variant.isDefaultVariant() && !request.active()) {
            throw new ApiException(ErrorCode.REQUEST_INVALID,
                    "The default variant carries the list price; deactivate the product instead");
        }
        variant.update(request.name().trim(), price(request.price(), request.currency()), request.active());
        variants.flush();
        return CatalogMapper.toResponse(variant,
                inventory.availability(List.of(variantId)).getOrDefault(variantId, 0));
    }

    public CategoryResponse createCategory(CategoryRequest request) {
        requireParent(null, request.parentId());
        if (categories.existsBySlug(request.slug())) {
            throw new ApiException(ErrorCode.DUPLICATE_RESOURCE, "Category " + request.slug() + " already exists");
        }
        return CatalogMapper.toResponse(categories.saveAndFlush(
                new Category(request.name().trim(), request.slug(), request.parentId())));
    }

    public CategoryResponse updateCategory(long categoryId, CategoryRequest request) {
        Category category = findCategory(categoryId);
        requireParent(categoryId, request.parentId());
        if (!category.getSlug().equals(request.slug()) && categories.existsBySlug(request.slug())) {
            throw new ApiException(ErrorCode.DUPLICATE_RESOURCE, "Category " + request.slug() + " already exists");
        }
        category.update(request.name().trim(), request.slug(), request.parentId());
        categories.flush();
        return CatalogMapper.toResponse(category);
    }

    public void deleteCategory(long categoryId) {
        Category category = findCategory(categoryId);
        if (products.existsByCategoryId(categoryId) || categories.existsByParentId(categoryId)) {
            throw new ApiException(ErrorCode.CATEGORY_IN_USE, "Move its products and subcategories first");
        }
        categories.delete(category);
    }

    /** Walks up from the new parent; meeting the category itself would close a loop. */
    private void requireParent(Long categoryId, Long parentId) {
        Set<Long> seen = new HashSet<>();
        for (Long current = parentId; current != null; current = findCategory(current).getParentId()) {
            if (current.equals(categoryId) || !seen.add(current)) {
                throw new ApiException(ErrorCode.REQUEST_INVALID, "A category cannot be placed below itself");
            }
        }
    }

    private String newSku(String sku) {
        if (variants.existsBySku(sku)) {
            throw new ApiException(ErrorCode.DUPLICATE_RESOURCE, "SKU " + sku + " already exists");
        }
        return sku;
    }

    private Money price(BigDecimal amount, String currency) {
        if (!properties.currency().equals(currency)) {
            throw new ApiException(ErrorCode.CURRENCY_NOT_SUPPORTED,
                    "This store sells in " + properties.currency());
        }
        Money price = Money.of(amount, currency);
        if (price.amount().compareTo(amount) != 0) {
            throw new ApiException(ErrorCode.REQUEST_INVALID, amount + " has too many decimals for " + currency);
        }
        return price;
    }

    private static void requireVersion(long current, long expected) {
        if (current != expected) {
            throw new ApiException(ErrorCode.VERSION_CONFLICT, "Somebody changed this in the meantime; reload it",
                    Map.of("currentVersion", current));
        }
    }

    private Product findProduct(long productId) {
        return products.findByIdAndDeletedAtIsNull(productId)
                .orElseThrow(() -> new ApiException(ErrorCode.PRODUCT_NOT_FOUND, "Product " + productId + " not found"));
    }

    private Category findCategory(long categoryId) {
        return categories.findById(categoryId)
                .orElseThrow(() -> new ApiException(ErrorCode.CATEGORY_NOT_FOUND, "Category not found"));
    }

    private ProductResponse toResponse(Product product) {
        List<Long> ids = product.getVariants().stream().map(ProductVariant::getId).toList();
        return CatalogMapper.toResponse(product, product.getVariants(), inventory.availability(ids));
    }
}
