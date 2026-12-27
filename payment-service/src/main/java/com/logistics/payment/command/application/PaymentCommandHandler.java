package com.logistics.payment.command.application;

import java.time.Clock;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.logistics.payment.command.domain.Payment;
import com.logistics.payment.command.domain.PaymentRepository;
import com.logistics.payment.command.gateway.PaymentGateway;
import com.logistics.payment.event.PaymentEventType;
import com.logistics.payment.shared.PaymentNotFoundException;
import com.logistics.payment.shared.PaymentStatus;

/** Write side. Used by both the REST controller and the Kafka saga listener. */
@Service
public class PaymentCommandHandler {

    private final PaymentRepository payments;
    private final PaymentGateway gateway;
    private final PaymentEventRecorder events;
    private final Clock clock;

    public PaymentCommandHandler(PaymentRepository payments, PaymentGateway gateway,
                                 PaymentEventRecorder events, Clock clock) {
        this.payments = payments;
        this.gateway = gateway;
        this.events = events;
        this.clock = clock;
    }

    /**
     * Charges the order. Idempotent per orderId: a repeated command (saga retry, client retry) returns the
     * existing payment without charging again. A declined charge is a normal outcome (status FAILED), not an error.
     */
    @Transactional
    public CommandResult handle(ProcessPaymentCommand cmd) {
        Optional<Payment> existing = payments.findByOrderId(cmd.orderId());
        if (existing.isPresent()) {
            return result(existing.get(), false);
        }

        Payment payment = Payment.initiate(cmd.orderId(), cmd.customerId(), cmd.amount(), cmd.currency(),
                cmd.method(), clock.instant());

        PaymentGateway.Result charge = gateway.charge(new PaymentGateway.Request(
                cmd.orderId(), cmd.customerId(), cmd.amount(), cmd.currency(), cmd.method(), cmd.paymentToken()));

        PaymentEventType eventType;
        if (charge.success()) {
            payment.complete(charge.reference(), clock.instant());
            eventType = PaymentEventType.PAYMENT_COMPLETED;
        } else {
            payment.fail(charge.failureReason(), clock.instant());
            eventType = PaymentEventType.PAYMENT_FAILED;
        }

        payments.save(payment);
        events.record(eventType, payment, cmd.sagaId());
        return result(payment, true);
    }

    /**
     * Refunds a completed payment (saga compensation or manual). Idempotent: refunding an already refunded
     * payment is a no-op. Refunding a payment that is not COMPLETED/REFUNDED throws InvalidPaymentStateException.
     */
    @Transactional
    public CommandResult handle(RefundPaymentCommand cmd) {
        Payment payment = find(cmd);

        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            return result(payment, false);
        }

        payment.refund(cmd.reason(), clock.instant());
        payments.save(payment);
        events.record(PaymentEventType.PAYMENT_REFUNDED, payment, cmd.sagaId());
        return result(payment, true);
    }

    private Payment find(RefundPaymentCommand cmd) {
        if (cmd.paymentId() != null) {
            return payments.findById(cmd.paymentId())
                    .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + cmd.paymentId()));
        }
        if (cmd.orderId() != null) {
            return payments.findByOrderId(cmd.orderId())
                    .orElseThrow(() -> new PaymentNotFoundException("No payment for order: " + cmd.orderId()));
        }
        throw new IllegalArgumentException("Refund requires a paymentId or an orderId");
    }

    private CommandResult result(Payment p, boolean changed) {
        return new CommandResult(p.getId(), p.getOrderId(), p.getStatus(), changed);
    }
}
