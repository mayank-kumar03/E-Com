package com.example.ecom_proj.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** The {@code app.*} lines of application.properties. */
@Validated
@ConfigurationProperties("app")
public record AppProperties(String adminKey, @NotNull @Pattern(regexp = "[A-Z]{3}") String currency,
                            @Min(1) int maxQuantityPerItem) {

    @Override
    public String toString() {
        return "AppProperties[currency=" + currency + "]"; // keeps the key out of logs
    }
}
