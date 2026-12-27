package com.logistics.payment.command.gateway;

import java.math.BigDecimal;

import com.logistics.payment.shared.PaymentMethod;

/** Port to the external payment provider. Swap the implementation to integrate a real gateway. */
public interface PaymentGateway {

    Result charge(Request request);

    record Request(String orderId, String customerId, BigDecimal amount, String currency,
                   PaymentMethod method, String paymentToken) {
    }

    record Result(boolean success, String reference, String failureReason) {

        public static Result approved(String reference) {
            return new Result(true, reference, null);
        }

        public static Result declined(String reason) {
            return new Result(false, null, reason);
        }
    }
}
