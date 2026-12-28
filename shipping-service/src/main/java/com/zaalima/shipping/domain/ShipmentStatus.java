package com.zaalima.shipping.domain;

public enum ShipmentStatus {
    CREATED,
    SHIPPED,
    IN_TRANSIT,
    DELIVERED,
    CANCELLED;

    public boolean canTransitionTo(ShipmentStatus nextStatus) {

        if (nextStatus == null || this == nextStatus) {
            return false;
        }

        return switch (this) {
            case CREATED ->
                    nextStatus == SHIPPED ||
                    nextStatus == CANCELLED;

            case SHIPPED ->
                    nextStatus == IN_TRANSIT;

            case IN_TRANSIT ->
                    nextStatus == DELIVERED;

            case DELIVERED, CANCELLED -> false;
        };
    }
}