package com.example.ecom_proj.controller;

import com.example.ecom_proj.dto.OrderDtos.CancelRequest;
import com.example.ecom_proj.dto.OrderDtos.OrderResponse;
import com.example.ecom_proj.dto.OrderDtos.PlaceOrderRequest;
import com.example.ecom_proj.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The order number works like a tracking link: whoever knows it can see the order. It cannot be guessed. */
@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    /** Orders everything in the cart. Repeating the call returns the same order. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@RequestHeader(CartController.TOKEN) String cartToken,
                               @Valid @RequestBody PlaceOrderRequest request) {
        return orders.place(cartToken, request);
    }

    @GetMapping("/{orderNumber}")
    public OrderResponse get(@PathVariable String orderNumber) {
        return orders.get(orderNumber);
    }

    @PostMapping("/{orderNumber}/cancel")
    public OrderResponse cancel(@PathVariable String orderNumber, @Valid @RequestBody CancelRequest request) {
        return orders.cancelByCustomer(orderNumber, request.reason());
    }
}
