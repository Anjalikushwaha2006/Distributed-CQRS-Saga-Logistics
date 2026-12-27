package com.logistics.payment.query.api;

import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.logistics.payment.shared.PaymentStatus;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Query side of the REST API. Read-only; served from the read model. */
@RestController
@RequestMapping("/api/payments")
@Tag(name = "Payment queries")
public class PaymentQueryController {

    private final PaymentQueryService queries;

    public PaymentQueryController(PaymentQueryService queries) {
        this.queries = queries;
    }

    @GetMapping("/{paymentId}")
    @Operation(summary = "Get a payment by id")
    public PaymentResponse getById(@PathVariable UUID paymentId) {
        return PaymentResponse.from(queries.getById(paymentId));
    }

    @GetMapping("/{paymentId}/status")
    @Operation(summary = "Get just the status of a payment")
    public PaymentStatusResponse getStatus(@PathVariable UUID paymentId) {
        return PaymentStatusResponse.from(queries.getById(paymentId));
    }

    @GetMapping("/by-order/{orderId}")
    @Operation(summary = "Get the payment for an order")
    public PaymentResponse getByOrder(@PathVariable String orderId) {
        return PaymentResponse.from(queries.getByOrderId(orderId));
    }

    @GetMapping("/by-order/{orderId}/status")
    @Operation(summary = "Get the payment status for an order")
    public PaymentStatusResponse getStatusByOrder(@PathVariable String orderId) {
        return PaymentStatusResponse.from(queries.getByOrderId(orderId));
    }

    @GetMapping
    @Operation(summary = "List payments, optionally filtered by status and/or customer (newest first)")
    public PageResponse<PaymentResponse> list(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) String customerId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(queries.search(status, customerId, pageable), PaymentResponse::from);
    }
}
