package com.zaalima.order.event;

// Ella command/event peyargalum oru idathula (typo varaama irukka)
public final class EventTypes {
    private EventTypes() {}

    // Order -> matha services (commands)
    public static final String RESERVE_STOCK = "ReserveStock";
    public static final String PROCESS_PAYMENT = "ProcessPayment";
    public static final String CREATE_SHIPMENT = "CreateShipment";
    // Compensation (rollback) commands
    public static final String RELEASE_STOCK = "ReleaseStock";
    public static final String REFUND_PAYMENT = "RefundPayment";

    // Order-oda own event
    public static final String ORDER_CREATED = "OrderCreated";

    // Matha services -> Order (events)
    public static final String STOCK_RESERVED = "StockReserved";
    public static final String STOCK_RESERVATION_FAILED = "StockReservationFailed";
    public static final String PAYMENT_SUCCESSFUL = "PaymentSuccessful";
    public static final String PAYMENT_FAILED = "PaymentFailed";
    public static final String SHIPMENT_CREATED = "ShipmentCreated";
    public static final String SHIPMENT_FAILED = "ShipmentFailed";
}
