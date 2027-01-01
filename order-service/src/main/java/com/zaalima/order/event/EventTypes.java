package com.zaalima.order.event;

// All command and event names in one place to avoid typos
public final class EventTypes {
    private EventTypes() {}

    // Commands sent by the Order Service to the other services
    public static final String RESERVE_STOCK = "ReserveStock";
    public static final String PROCESS_PAYMENT = "ProcessPayment";
    public static final String CREATE_SHIPMENT = "CreateShipment";
    // Compensation (rollback) commands
    public static final String RELEASE_STOCK = "ReleaseStock";
    public static final String REFUND_PAYMENT = "RefundPayment";

    // The Order Service's own event
    public static final String ORDER_CREATED = "OrderCreated";

    // Events sent back by the other services
    public static final String STOCK_RESERVED = "StockReserved";
    public static final String STOCK_RESERVATION_FAILED = "StockReservationFailed";
    public static final String PAYMENT_SUCCESSFUL = "PaymentSuccessful";
    public static final String PAYMENT_FAILED = "PaymentFailed";
    public static final String SHIPMENT_CREATED = "ShipmentCreated";
    public static final String SHIPMENT_FAILED = "ShipmentFailed";
}
