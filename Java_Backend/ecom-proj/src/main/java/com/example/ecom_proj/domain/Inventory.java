package com.example.ecom_proj.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Stock of one variant. Changed only under the row lock taken by {@code InventoryRepository.lockAll}. */
@Entity
@Table(name = "inventory")
public class Inventory extends TimestampedEntity {

    @Id
    @Column(name = "variant_id")
    private Long variantId;

    @Column(nullable = false)
    private int quantity;

    protected Inventory() {
    }

    public Inventory(Long variantId, int quantity) {
        this.variantId = variantId;
        this.quantity = quantity;
    }

    /** @return false, changing nothing, if the stock would drop below zero */
    public boolean tryChange(int delta) {
        long target = (long) quantity + delta;
        if (target < 0 || target > Integer.MAX_VALUE) {
            return false;
        }
        quantity = (int) target;
        return true;
    }

    public Long getVariantId() {
        return variantId;
    }

    public int getQuantity() {
        return quantity;
    }
}
