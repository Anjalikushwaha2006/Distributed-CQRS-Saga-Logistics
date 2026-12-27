package com.logistics.payment.query.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.logistics.payment.event.PaymentEvent;
import com.logistics.payment.shared.PaymentMethod;
import com.logistics.payment.shared.PaymentStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * Query-side read model: a denormalised table owned by the projector and read by the query API.
 * It never touches the command-side {@code Payment} entity; it is built purely from {@link PaymentEvent}s.
 */
@Entity
@Table(name = "payment_view", indexes = {
        @Index(name = "idx_payment_view_order", columnList = "orderId", unique = true),
        @Index(name = "idx_payment_view_customer", columnList = "customerId"),
        @Index(name = "idx_payment_view_status", columnList = "status")
})
public class PaymentView {

    @Id
    private UUID paymentId;

    @Column(nullable = false)
    private String orderId;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    private String reason;

    private String gatewayReference;

    /** Sequence of the last event applied; used to ignore duplicate or out-of-order events. */
    @Column(name = "event_sequence", nullable = false)
    private long sequence;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected PaymentView() {
    }

    public static PaymentView startingFrom(PaymentEvent firstEvent) {
        PaymentView v = new PaymentView();
        v.paymentId = firstEvent.paymentId();
        v.createdAt = firstEvent.occurredAt();
        v.sequence = 0;
        return v;
    }

    public boolean isOlderThan(PaymentEvent event) {
        return sequence < event.sequence();
    }

    public void apply(PaymentEvent event) {
        this.orderId = event.orderId();
        this.customerId = event.customerId();
        this.amount = event.amount();
        this.currency = event.currency();
        this.paymentMethod = event.paymentMethod();
        this.status = event.status();
        this.reason = event.reason();
        this.gatewayReference = event.gatewayReference();
        this.sequence = event.sequence();
        this.updatedAt = event.occurredAt();
    }

    public UUID getPaymentId() {
        return paymentId;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getReason() {
        return reason;
    }

    public String getGatewayReference() {
        return gatewayReference;
    }

    public long getSequence() {
        return sequence;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
