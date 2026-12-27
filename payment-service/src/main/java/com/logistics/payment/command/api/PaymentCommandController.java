package com.logistics.payment.command.api;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.logistics.payment.command.application.CommandResult;
import com.logistics.payment.command.application.PaymentCommandHandler;
import com.logistics.payment.command.application.ProcessPaymentCommand;
import com.logistics.payment.command.application.RefundPaymentCommand;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Command side of the REST API. Writes only; reads are served by the query controller. */
@RestController
@RequestMapping("/api/payments")
@Tag(name = "Payment commands")
public class PaymentCommandController {

    private final PaymentCommandHandler handler;

    public PaymentCommandController(PaymentCommandHandler handler) {
        this.handler = handler;
    }

    @PostMapping
    @Operation(summary = "Process a payment for an order",
            description = "201 for a new payment (its status may be COMPLETED or FAILED), "
                    + "200 if a payment for this orderId already exists (idempotent replay).")
    public ResponseEntity<PaymentCommandResponse> process(@Valid @RequestBody ProcessPaymentRequest request) {
        CommandResult result = handler.handle(new ProcessPaymentCommand(
                request.orderId(), request.customerId(), request.amount(), request.currency(),
                request.paymentMethod(), request.paymentToken(), request.sagaId()));

        PaymentCommandResponse body = PaymentCommandResponse.from(result);
        if (!result.changed()) {
            return ResponseEntity.ok(body);
        }
        return ResponseEntity.created(URI.create("/api/payments/" + result.paymentId())).body(body);
    }

    @PostMapping("/{paymentId}/refund")
    @Operation(summary = "Refund a completed payment",
            description = "200 on success or if already refunded; 409 if the payment is not COMPLETED; 404 if unknown.")
    public ResponseEntity<PaymentCommandResponse> refund(@PathVariable UUID paymentId,
                                                         @Valid @RequestBody(required = false) RefundPaymentRequest request) {
        String reason = request != null ? request.reason() : null;
        String sagaId = request != null ? request.sagaId() : null;
        CommandResult result = handler.handle(RefundPaymentCommand.byPaymentId(paymentId, reason, sagaId));
        return ResponseEntity.status(HttpStatus.OK).body(PaymentCommandResponse.from(result));
    }
}
