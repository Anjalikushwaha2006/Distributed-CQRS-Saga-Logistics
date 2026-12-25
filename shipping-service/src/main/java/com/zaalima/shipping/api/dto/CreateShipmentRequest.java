package com.zaalima.shipping.api.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateShipmentRequest(
        @NotBlank String orderId,
        @NotBlank String origin,
        @NotBlank String destination
) {}