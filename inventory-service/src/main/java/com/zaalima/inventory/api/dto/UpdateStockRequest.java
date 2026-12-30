package com.zaalima.inventory.api.dto;

import jakarta.validation.constraints.Min;

public record UpdateStockRequest(
        @Min(value = 0, message = "quantity cannot be negative") int quantity
) {
}
