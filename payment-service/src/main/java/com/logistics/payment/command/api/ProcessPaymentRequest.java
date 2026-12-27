package com.logistics.payment.command.api;

import java.math.BigDecimal;

import com.logistics.payment.shared.PaymentMethod;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProcessPaymentRequest(
        @NotBlank @Size(max = 100) String orderId,
        @NotBlank @Size(max = 100) String customerId,
        @NotNull @DecimalMin(value = "0.01", message = "must be at least 0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount,
        @NotBlank @Pattern(regexp = "[A-Z]{3}", message = "must be a 3-letter ISO currency code, e.g. INR") String currency,
        @NotNull PaymentMethod paymentMethod,
        @Size(max = 200) String paymentToken,
        @Size(max = 100) String sagaId) {
}
