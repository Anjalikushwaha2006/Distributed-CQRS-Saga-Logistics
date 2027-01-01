package com.zaalima.order.domain;

// Tracks how far an order has progressed through the saga
public enum OrderStatus {
    CREATED,            // order created
    STOCK_RESERVED,     // inventory reserved the stock
    PAYMENT_COMPLETED,  // payment succeeded
    CONFIRMED,          // shipment created, order complete
    CANCELLED           // a step failed and the saga was rolled back
}
