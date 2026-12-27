package com.logistics.payment.command.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.logistics.payment.shared.InvalidPaymentStateException;
import com.logistics.payment.shared.PaymentMethod;
import com.logistics.payment.shared.PaymentStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Command-side aggregate (write model). All state changes go through the methods below so the lifecycle rules
 * live in one place: PENDING -> COMPLETED | FAILED, COMPLETED -> REFUNDED.
 */
@Entity
@Table(name = "payments")
public class Payment {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String orderId;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    /** Failure or refund reason. */
    private String reason;

    private String gatewayReference;

    /** Incremented on every state transition; copied onto events so the read side can order them. */
    @Column(name = "event_sequence", nullable = false)
    private long sequence;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    /** Optimistic locking, so two concurrent refunds cannot both succeed. */
    @Version
    private Long version;

    protected Payment() {
    }

    public static Payment initiate(String orderId, String customerId, BigDecimal amount, String currency,
                                   PaymentMethod method, Instant now) {
        Payment p = new Payment();
        p.id = UUID.randomUUID();
        p.orderId = orderId;
        p.customerId = customerId;
        p.amount = amount;
        p.currency = currency;
        p.method = method;
        p.status = PaymentStatus.PENDING;
        p.sequence = 0;
        p.createdAt = now;
        p.updatedAt = now;
        return p;
    }

    public void complete(String gatewayReference, Instant now) {
        requireStatus(PaymentStatus.PENDING, "complete");
        this.status = PaymentStatus.COMPLETED;
        this.gatewayReference = gatewayReference;
        touch(now);
    }

    public void fail(String reason, Instant now) {
        requireStatus(PaymentStatus.PENDING, "fail");
        this.status = PaymentStatus.FAILED;
        this.reason = reason;
        touch(now);
    }

    public void refund(String reason, Instant now) {
        requireStatus(PaymentStatus.COMPLETED, "refund");
        this.status = PaymentStatus.REFUNDED;
        this.reason = reason;
        touch(now);
    }

    private void requireStatus(PaymentStatus expected, String action) {
        if (status != expected) {
            throw new InvalidPaymentStateException(
                    "Cannot " + action + " payment " + id + " in status " + status + " (expected " + expected + ")");
        }
    }

    private void touch(Instant now) {
        this.sequence++;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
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

    public PaymentMethod getMethod() {
        return method;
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
