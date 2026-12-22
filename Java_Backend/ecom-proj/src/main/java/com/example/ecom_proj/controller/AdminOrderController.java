package com.example.ecom_proj.controller;

import com.example.ecom_proj.config.WebConfig;
import com.example.ecom_proj.domain.OrderStatus;
import com.example.ecom_proj.dto.OrderDtos.ChangeStatusRequest;
import com.example.ecom_proj.dto.OrderDtos.OrderResponse;
import com.example.ecom_proj.dto.OrderDtos.OrderSummaryResponse;
import com.example.ecom_proj.dto.PageResponse;
import com.example.ecom_proj.service.OrderService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@SecurityRequirement(name = WebConfig.ADMIN_KEY)
@RequestMapping("/api/v1/admin/orders")
public class AdminOrderController {

    private final OrderService orders;

    public AdminOrderController(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping
    public PageResponse<OrderSummaryResponse> list(@RequestParam(required = false) OrderStatus status,
                                                   @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
                                                   @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return orders.list(status, page, size);
    }

    /** PACKED, SHIPPED, DELIVERED or CANCELLED. Cancelling puts the stock back. */
    @PutMapping("/{orderNumber}/status")
    public OrderResponse changeStatus(@PathVariable String orderNumber,
                                      @Valid @RequestBody ChangeStatusRequest request) {
        return orders.changeStatus(orderNumber, request.status(), request.reason());
    }
}
