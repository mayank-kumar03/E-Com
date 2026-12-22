package com.example.ecom_proj.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record ShippingAddress(
        @Column(name = "ship_name", nullable = false, length = 120, updatable = false) String name,
        @Column(name = "ship_line1", nullable = false, length = 200, updatable = false) String line1,
        @Column(name = "ship_line2", length = 200, updatable = false) String line2,
        @Column(name = "ship_city", nullable = false, length = 120, updatable = false) String city,
        @Column(name = "ship_region", length = 40, updatable = false) String region,
        @Column(name = "ship_postal_code", nullable = false, length = 20, updatable = false) String postalCode,
        @Column(name = "ship_country", nullable = false, length = 2, updatable = false) String country) {
}
