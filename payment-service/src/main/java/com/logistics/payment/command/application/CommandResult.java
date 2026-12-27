package com.logistics.payment.command.application;

import java.util.UUID;

import com.logistics.payment.shared.PaymentStatus;

/**
 * Minimal acknowledgement returned by the command side (commands do not return read models).
 *
 * @param changed false when the command was a duplicate and nothing was done (idempotent replay)
 */
public record CommandResult(UUID paymentId, String orderId, PaymentStatus status, boolean changed) {
}
