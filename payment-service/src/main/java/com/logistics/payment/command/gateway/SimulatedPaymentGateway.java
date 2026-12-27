package com.logistics.payment.command.gateway;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Deterministic fake gateway so the saga can be demonstrated without a real provider.
 * <ul>
 *   <li>amount above payment.gateway.max-amount: declined (limit exceeded)</li>
 *   <li>token "tok_decline": declined (card declined)</li>
 *   <li>token "tok_insufficient_funds": declined (insufficient funds)</li>
 *   <li>anything else: approved</li>
 * </ul>
 */
@Component
public class SimulatedPaymentGateway implements PaymentGateway {

    private final BigDecimal maxAmount;

    public SimulatedPaymentGateway(@Value("${payment.gateway.max-amount:100000}") BigDecimal maxAmount) {
        this.maxAmount = maxAmount;
    }

    @Override
    public Result charge(Request request) {
        if (request.amount().compareTo(maxAmount) > 0) {
            return Result.declined("Amount exceeds the gateway limit of " + maxAmount);
        }
        if ("tok_decline".equals(request.paymentToken())) {
            return Result.declined("Card declined");
        }
        if ("tok_insufficient_funds".equals(request.paymentToken())) {
            return Result.declined("Insufficient funds");
        }
        return Result.approved("SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
    }
}
