package com.logistics.payment.query.projection;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.logistics.payment.event.PaymentEvent;
import com.logistics.payment.query.model.PaymentView;
import com.logistics.payment.query.model.PaymentViewRepository;

/**
 * Keeps the read model in step with the command side. Runs after the command transaction commits (in its own
 * transaction), so the write never depends on the projection. Applying is idempotent and order-safe: an event
 * whose sequence is not newer than the view's is ignored.
 */
@Component
public class PaymentProjector {

    private static final Logger log = LoggerFactory.getLogger(PaymentProjector.class);

    private final PaymentViewRepository views;

    public PaymentProjector(PaymentViewRepository views) {
        this.views = views;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(PaymentEvent event) {
        PaymentView view = views.findById(event.paymentId()).orElseGet(() -> PaymentView.startingFrom(event));

        if (!view.isOlderThan(event)) {
            log.debug("Ignoring stale/duplicate event {} for payment {}", event.eventId(), event.paymentId());
            return;
        }

        view.apply(event);
        views.save(view);
    }
}
