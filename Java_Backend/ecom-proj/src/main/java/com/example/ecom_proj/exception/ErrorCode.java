package com.example.ecom_proj.exception;

/** Stable, machine-readable error codes. The web layer decides which HTTP status each category maps to. */
public enum ErrorCode {

    PRODUCT_NOT_FOUND(Category.NOT_FOUND),
    CATEGORY_NOT_FOUND(Category.NOT_FOUND),
    VARIANT_NOT_FOUND(Category.NOT_FOUND),
    CART_NOT_FOUND(Category.NOT_FOUND),
    CART_ITEM_NOT_FOUND(Category.NOT_FOUND),
    ORDER_NOT_FOUND(Category.NOT_FOUND),

    DUPLICATE_RESOURCE(Category.CONFLICT),
    VERSION_CONFLICT(Category.CONFLICT),
    INSUFFICIENT_STOCK(Category.CONFLICT),
    PRICE_CHANGED(Category.CONFLICT),
    ORDER_STATE_INVALID(Category.CONFLICT),
    CATEGORY_IN_USE(Category.CONFLICT),

    CART_EMPTY(Category.UNPROCESSABLE),
    ITEM_UNAVAILABLE(Category.UNPROCESSABLE),
    QUANTITY_LIMIT_EXCEEDED(Category.UNPROCESSABLE),
    CURRENCY_NOT_SUPPORTED(Category.UNPROCESSABLE),

    REQUEST_INVALID(Category.BAD_REQUEST),
    ADMIN_KEY_REQUIRED(Category.UNAUTHENTICATED),
    ADMIN_DISABLED(Category.FORBIDDEN);

    public enum Category {
        BAD_REQUEST, UNAUTHENTICATED, FORBIDDEN, NOT_FOUND, CONFLICT, UNPROCESSABLE
    }

    private final Category category;

    ErrorCode(Category category) {
        this.category = category;
    }

    public Category category() {
        return category;
    }
}
