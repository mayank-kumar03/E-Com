package com.example.ecom_proj.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "products")
public class Product extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false, length = 120)
    private String brand;

    @Column(name = "release_date")
    private LocalDate releaseDate;

    @Column(nullable = false)
    private boolean active;

    /** Set instead of deleting the row, because orders still refer to its variants. */
    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Version
    private long version;

    @OneToMany(mappedBy = "product", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<ProductVariant> variants = new ArrayList<>();

    protected Product() {
    }

    public Product(Category category, String name, String description, String brand, LocalDate releaseDate,
                   boolean active) {
        update(category, name, description, brand, releaseDate, active);
    }

    public final void update(Category category, String name, String description, String brand, LocalDate releaseDate,
                             boolean active) {
        this.category = category;
        this.name = name;
        this.description = description;
        this.brand = brand;
        this.releaseDate = releaseDate;
        this.active = active;
    }

    /** The first variant becomes the default one, whose price is the list price. */
    public ProductVariant addVariant(String sku, String variantName, Money price) {
        ProductVariant variant = new ProductVariant(this, sku, variantName, price, variants.isEmpty());
        variants.add(variant);
        return variant;
    }

    public void softDelete(Instant now) {
        this.deletedAt = now;
        this.active = false;
    }

    public boolean isPurchasable() {
        return active && deletedAt == null;
    }

    public Long getId() {
        return id;
    }

    public Category getCategory() {
        return category;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getBrand() {
        return brand;
    }

    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    public boolean isActive() {
        return active;
    }

    public long getVersion() {
        return version;
    }

    public List<ProductVariant> getVariants() {
        return Collections.unmodifiableList(variants);
    }
}
