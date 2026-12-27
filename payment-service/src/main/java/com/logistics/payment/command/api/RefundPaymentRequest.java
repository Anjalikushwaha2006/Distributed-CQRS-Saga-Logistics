package com.logistics.payment.command.api;

import jakarta.validation.constraints.Size;

public record RefundPaymentRequest(
        @Size(max = 255) String reason,
        @Size(max = 100) String sagaId) {
}
