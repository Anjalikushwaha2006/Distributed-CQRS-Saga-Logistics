package com.logistics.payment.command.api;

import java.util.UUID;

import com.logistics.payment.command.application.CommandResult;
import com.logistics.payment.shared.PaymentStatus;

public record PaymentCommandResponse(UUID paymentId, String orderId, PaymentStatus status) {

    static PaymentCommandResponse from(CommandResult r) {
        return new PaymentCommandResponse(r.paymentId(), r.orderId(), r.status());
    }
}
