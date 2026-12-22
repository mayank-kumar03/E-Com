package com.example.ecom_proj.repository;

import com.example.ecom_proj.domain.Inventory;
import com.example.ecom_proj.domain.Product;
import com.example.ecom_proj.domain.ProductVariant;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ProductSpecifications {

    private static final char ESCAPE = '\\';

    private ProductSpecifications() {
    }

    /** Filters and sorts the public catalog. Joining the single default variant cannot duplicate products. */
    public static Specification<Product> matching(ProductFilter filter) {
        return (root, query, cb) -> {
            Join<Product, ProductVariant> defaultVariant = root.join("variants", JoinType.INNER);
            List<Predicate> where = new ArrayList<>();
            where.add(cb.isTrue(defaultVariant.get("defaultVariant")));
            where.add(cb.isTrue(root.get("active")));
            where.add(cb.isNull(root.get("deletedAt")));

            if (hasText(filter.q())) {
                String pattern = "%" + escapeLike(filter.q().trim().toLowerCase(Locale.ROOT)) + "%";
                where.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern, ESCAPE),
                        cb.like(cb.lower(root.get("brand")), pattern, ESCAPE)));
            }
            if (hasText(filter.category())) {
                where.add(cb.equal(root.get("category").get("slug"), filter.category()));
            }
            if (hasText(filter.brand())) {
                where.add(cb.equal(cb.lower(root.get("brand")), filter.brand().trim().toLowerCase(Locale.ROOT)));
            }
            Expression<BigDecimal> price = defaultVariant.get("priceAmount");
            if (filter.minPrice() != null) {
                where.add(cb.greaterThanOrEqualTo(price, filter.minPrice()));
            }
            if (filter.maxPrice() != null) {
                where.add(cb.lessThanOrEqualTo(price, filter.maxPrice()));
            }
            if (Boolean.TRUE.equals(filter.inStock())) {
                where.add(cb.exists(inStock(root, query, cb)));
            }
            if (query.getResultType() == Product.class) { // the count query must not be ordered
                query.orderBy(ordering(filter.sort(), root, price, cb));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
    }

    private static Subquery<Integer> inStock(Root<Product> product, CriteriaQuery<?> query, CriteriaBuilder cb) {
        Subquery<Integer> subquery = query.subquery(Integer.class);
        Root<ProductVariant> variant = subquery.from(ProductVariant.class);
        Root<Inventory> stock = subquery.from(Inventory.class);
        return subquery.select(cb.literal(1)).where(
                cb.equal(variant.get("product"), product),
                cb.isTrue(variant.get("active")),
                cb.equal(stock.get("variantId"), variant.get("id")),
                cb.greaterThan(stock.get("quantity"), 0));
    }

    /** Ends with the id, so pages stay stable when many products share a price or a name. */
    private static List<Order> ordering(ProductSort sort, Root<Product> root, Expression<BigDecimal> price,
                                        CriteriaBuilder cb) {
        Expression<LocalDate> released = root.get("releaseDate");
        Expression<String> name = root.get("name");
        Order byId = cb.asc(root.get("id"));
        return switch (sort) {
            case ID -> List.of(byId);
            case NAME -> List.of(cb.asc(cb.lower(name)), byId);
            case PRICE_ASC -> List.of(cb.asc(price), byId);
            case PRICE_DESC -> List.of(cb.desc(price), byId);
            case NEWEST -> List.of(cb.desc(cb.coalesce(released, LocalDate.of(1970, 1, 1))), byId);
        };
    }

    static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static boolean hasText(String text) {
        return text != null && !text.isBlank();
    }
}
