package com.example.ecom_proj.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;

/** The thing that is actually priced, stocked and sold. */
@Entity
@Table(name = "product_variants")
public class ProductVariant extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false, updatable = false)
    private Product product;

    @Column(nullable = false, length = 64, updatable = false)
    private String sku;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "price_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal priceAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "is_default", nullable = false)
    private boolean defaultVariant;

    @Column(nullable = false)
    private boolean active = true;

    @Version
    private long version;

    protected ProductVariant() {
    }

    ProductVariant(Product product, String sku, String name, Money price, boolean defaultVariant) {
        this.product = product;
        this.sku = sku;
        this.defaultVariant = defaultVariant;
        update(name, price, true);
    }

    public final void update(String name, Money price, boolean active) {
        this.name = name;
        this.priceAmount = price.amount();
        this.currency = price.currencyCode();
        this.active = active;
    }

    public boolean isPurchasable() {
        return active && product.isPurchasable();
    }

    public Money getPrice() {
        return Money.of(priceAmount, currency);
    }

    public Long getId() {
        return id;
    }

    public Product getProduct() {
        return product;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public boolean isDefaultVariant() {
        return defaultVariant;
    }

    public boolean isActive() {
        return active;
    }

    public long getVersion() {
        return version;
    }
}
