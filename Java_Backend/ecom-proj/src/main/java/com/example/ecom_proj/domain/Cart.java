package com.example.ecom_proj.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Belongs to whoever holds its token. Writers lock the cart row first. */
@Entity
@Table(name = "carts")
public class Cart extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", nullable = false, length = 64, updatable = false)
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CartStatus status = CartStatus.ACTIVE;

    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<CartItem> items = new ArrayList<>();

    protected Cart() {
    }

    public Cart(String tokenHash) {
        this.tokenHash = tokenHash;
    }

    public Optional<CartItem> findItem(Long variantId) {
        return items.stream().filter(item -> item.getVariantId().equals(variantId)).findFirst();
    }

    public int quantityOf(Long variantId) {
        return findItem(variantId).map(CartItem::getQuantity).orElse(0);
    }

    /** Sets the quantity, adding the line if needed. */
    public void putItem(Long variantId, int quantity, Instant now) {
        findItem(variantId).ifPresentOrElse(
                item -> item.setQuantity(quantity),
                () -> items.add(new CartItem(this, variantId, quantity)));
        touch(now);
    }

    public boolean removeItem(Long variantId, Instant now) {
        boolean removed = items.removeIf(item -> item.getVariantId().equals(variantId));
        if (removed) {
            touch(now);
        }
        return removed;
    }

    public void markOrdered() {
        this.status = CartStatus.ORDERED;
    }

    public Long getId() {
        return id;
    }

    public CartStatus getStatus() {
        return status;
    }

    public List<CartItem> getItems() {
        return Collections.unmodifiableList(items);
    }
}
