package com.zaalima.order.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

// Request body for creating an order, with validation
public record CreateOrderRequest(
        @NotBlank String customerName,
        @NotBlank String productId,
        @Min(1) int quantity
) {}
