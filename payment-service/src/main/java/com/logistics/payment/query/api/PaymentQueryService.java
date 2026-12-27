package com.logistics.payment.query.api;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.logistics.payment.query.model.PaymentView;
import com.logistics.payment.query.model.PaymentViewRepository;
import com.logistics.payment.shared.PaymentNotFoundException;
import com.logistics.payment.shared.PaymentStatus;

/** Read side. Reads only from the PaymentView table. */
@Service
@Transactional(readOnly = true)
public class PaymentQueryService {

    private final PaymentViewRepository views;

    public PaymentQueryService(PaymentViewRepository views) {
        this.views = views;
    }

    public PaymentView getById(UUID paymentId) {
        return views.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + paymentId));
    }

    public PaymentView getByOrderId(String orderId) {
        return views.findByOrderId(orderId)
                .orElseThrow(() -> new PaymentNotFoundException("No payment for order: " + orderId));
    }

    public Page<PaymentView> search(PaymentStatus status, String customerId, Pageable pageable) {
        Specification<PaymentView> spec = Specification.where(null);
        if (status != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), status));
        }
        if (customerId != null && !customerId.isBlank()) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("customerId"), customerId));
        }
        return views.findAll(spec, pageable);
    }
}
