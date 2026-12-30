package com.zaalima.shipping.event;

public record CreateShipmentPayload(
        String customerName,
        String productId,
        int quantity
) {
}
