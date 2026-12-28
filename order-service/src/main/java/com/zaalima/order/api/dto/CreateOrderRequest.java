package com.zaalima.order.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

// Order create panna varra request body, validation-oda
public record CreateOrderRequest(
        @NotBlank String customerName,
        @NotBlank String productId,
        @Min(1) int quantity
) {}
