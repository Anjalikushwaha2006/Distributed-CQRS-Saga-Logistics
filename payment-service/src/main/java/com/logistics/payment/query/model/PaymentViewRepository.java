package com.logistics.payment.query.model;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PaymentViewRepository extends JpaRepository<PaymentView, UUID>, JpaSpecificationExecutor<PaymentView> {

    Optional<PaymentView> findByOrderId(String orderId);
}
