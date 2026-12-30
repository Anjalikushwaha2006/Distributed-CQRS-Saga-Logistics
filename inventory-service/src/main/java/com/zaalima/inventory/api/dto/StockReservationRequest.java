package com.zaalima.inventory.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record StockReservationRequest(
        @NotBlank String orderId,
        @NotBlank String productId,
        @Min(1) int quantity,
        String reason
) {
}