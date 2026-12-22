package com.example.ecom_proj.service;

import com.example.ecom_proj.config.AppProperties;
import com.example.ecom_proj.domain.Cart;
import com.example.ecom_proj.domain.CartItem;
import com.example.ecom_proj.domain.CartStatus;
import com.example.ecom_proj.domain.Money;
import com.example.ecom_proj.domain.ProductVariant;
import com.example.ecom_proj.dto.CartDtos.CartLineResponse;
import com.example.ecom_proj.dto.CartDtos.CartResponse;
import com.example.ecom_proj.dto.CartDtos.LineIssue;
import com.example.ecom_proj.dto.CartDtos.NewCartResponse;
import com.example.ecom_proj.exception.ApiException;
import com.example.ecom_proj.exception.ErrorCode;
import com.example.ecom_proj.repository.CartRepository;
import com.example.ecom_proj.repository.ProductVariantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Carts promise nothing: prices are current and stock is only checked. Placing the order takes the stock. */
@Service
@Transactional
public class CartService {

    private final CartRepository carts;
    private final ProductVariantRepository variants;
    private final InventoryService inventory;
    private final AppProperties properties;
    private final Clock clock;

    public CartService(CartRepository carts, ProductVariantRepository variants, InventoryService inventory,
                       AppProperties properties, Clock clock) {
        this.carts = carts;
        this.variants = variants;
        this.inventory = inventory;
        this.properties = properties;
        this.clock = clock;
    }

    public NewCartResponse create() {
        String token = SecureTokens.newCartToken();
        carts.save(new Cart(SecureTokens.sha256(token)));
        return new NewCartResponse(token);
    }

    @Transactional(readOnly = true)
    public CartResponse view(String token) {
        return toResponse(carts.findByTokenHashAndStatus(SecureTokens.sha256(token), CartStatus.ACTIVE)
                .orElseThrow(CartService::cartNotFound));
    }

    public CartResponse addItem(String token, long variantId, int quantity) {
        Cart cart = lockActive(token);
        setChecked(cart, variantId, Math.addExact(cart.quantityOf(variantId), quantity));
        return toResponse(cart);
    }

    public CartResponse setQuantity(String token, long variantId, int quantity) {
        Cart cart = lockActive(token);
        if (cart.findItem(variantId).isEmpty()) {
            throw itemNotFound();
        }
        setChecked(cart, variantId, quantity);
        return toResponse(cart);
    }

    public CartResponse removeItem(String token, long variantId) {
        Cart cart = lockActive(token);
        if (!cart.removeItem(variantId, clock.instant())) {
            throw itemNotFound();
        }
        return toResponse(cart);
    }

    private Cart lockActive(String token) {
        return carts.lockByTokenHash(SecureTokens.sha256(token)).filter(cart -> cart.getStatus() == CartStatus.ACTIVE)
                .orElseThrow(CartService::cartNotFound);
    }

    private void setChecked(Cart cart, long variantId, int quantity) {
        ProductVariant variant = variants.findAllWithProduct(List.of(variantId)).stream().findFirst()
                .orElseThrow(() -> new ApiException(ErrorCode.VARIANT_NOT_FOUND, "Variant not found"));
        if (!variant.isPurchasable()) {
            throw new ApiException(ErrorCode.ITEM_UNAVAILABLE, "This item is no longer sold");
        }
        int limit = properties.maxQuantityPerItem();
        if (quantity > limit) {
            throw new ApiException(ErrorCode.QUANTITY_LIMIT_EXCEEDED, "At most " + limit + " of an item per order",
                    Map.of("limit", limit));
        }
        int available = inventory.availability(List.of(variantId)).getOrDefault(variantId, 0);
        if (quantity > available) {
            throw new ApiException(ErrorCode.INSUFFICIENT_STOCK, "Only " + available + " left in stock",
                    Map.of("available", available));
        }
        cart.putItem(variantId, quantity, clock.instant());
    }

    private CartResponse toResponse(Cart cart) {
        List<Long> ids = cart.getItems().stream().map(CartItem::getVariantId).toList();
        Map<Long, ProductVariant> byId = variants.findAllWithProduct(ids).stream()
                .collect(Collectors.toMap(ProductVariant::getId, Function.identity()));
        Map<Long, Integer> available = inventory.availability(ids);
        Money total = Money.zero(properties.currency());
        List<CartLineResponse> lines = new ArrayList<>();
        for (CartItem item : cart.getItems()) {
            ProductVariant variant = byId.get(item.getVariantId());
            int inStock = available.getOrDefault(variant.getId(), 0);
            Money lineTotal = variant.getPrice().times(item.getQuantity());
            LineIssue issue = null;
            if (!variant.isPurchasable()) {
                issue = LineIssue.UNAVAILABLE;
            } else {
                total = total.plus(lineTotal);
                if (item.getQuantity() > inStock) {
                    issue = LineIssue.INSUFFICIENT_STOCK;
                }
            }
            lines.add(new CartLineResponse(variant.getId(), variant.getProduct().getId(), variant.getSku(),
                    variant.getProduct().getName(), variant.getName(), variant.getPrice().amount(),
                    item.getQuantity(), lineTotal.amount(), inStock, issue));
        }
        return new CartResponse(lines, total.currencyCode(), total.amount());
    }

    private static ApiException cartNotFound() {
        return new ApiException(ErrorCode.CART_NOT_FOUND, "Cart not found. Create one with POST /api/v1/cart");
    }

    private static ApiException itemNotFound() {
        return new ApiException(ErrorCode.CART_ITEM_NOT_FOUND, "This item is not in the cart");
    }
}
