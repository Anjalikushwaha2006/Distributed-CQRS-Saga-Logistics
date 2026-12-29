package com.zaalima.order.domain;

// Saga-vil order evvalavu dhooram pochu nu kaattum nilai
public enum OrderStatus {
    CREATED,            // order create aachu
    STOCK_RESERVED,     // Inventory stock reserve pannichu
    PAYMENT_COMPLETED,  // Payment success
    CONFIRMED,          // Shipment create aachu, order mudinjuduchu
    CANCELLED           // edhaavadhu fail aanadhaal rollback aachu
}
