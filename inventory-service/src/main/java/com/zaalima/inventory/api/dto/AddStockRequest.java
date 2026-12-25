package com.zaalima.inventory.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record AddStockRequest(
        @NotBlank(message = "productId is required") String productId,
        @NotBlank(message = "productName is required") String productName,
        @Min(value = 1, message = "quantity must be at least 1") int quantity
) {
}
