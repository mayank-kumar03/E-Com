package com.example.ecom_proj.controller;

import com.example.ecom_proj.dto.CartDtos.AddItemRequest;
import com.example.ecom_proj.dto.CartDtos.CartResponse;
import com.example.ecom_proj.dto.CartDtos.NewCartResponse;
import com.example.ecom_proj.dto.CartDtos.SetQuantityRequest;
import com.example.ecom_proj.service.CartService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Create a cart once, keep its token in the browser, and send it as X-Cart-Token from then on. */
@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    static final String TOKEN = "X-Cart-Token";

    private final CartService carts;

    public CartController(CartService carts) {
        this.carts = carts;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NewCartResponse create() {
        return carts.create();
    }

    @GetMapping
    public CartResponse view(@RequestHeader(TOKEN) String token) {
        return carts.view(token);
    }

    /** Adds to the quantity already there. */
    @PostMapping("/items")
    public CartResponse addItem(@RequestHeader(TOKEN) String token, @Valid @RequestBody AddItemRequest request) {
        return carts.addItem(token, request.variantId(), request.quantity());
    }

    @PutMapping("/items/{variantId}")
    public CartResponse setQuantity(@RequestHeader(TOKEN) String token, @PathVariable long variantId,
                                    @Valid @RequestBody SetQuantityRequest request) {
        return carts.setQuantity(token, variantId, request.quantity());
    }

    @DeleteMapping("/items/{variantId}")
    public CartResponse removeItem(@RequestHeader(TOKEN) String token, @PathVariable long variantId) {
        return carts.removeItem(token, variantId);
    }
}
