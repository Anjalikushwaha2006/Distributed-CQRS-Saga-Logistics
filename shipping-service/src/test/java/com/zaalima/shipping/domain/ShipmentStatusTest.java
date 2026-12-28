
package com.zaalima.shipping.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ShipmentStatusTest {

    @Test
    void createdCanTransitionToShipped() {
        assertTrue(
                ShipmentStatus.CREATED.canTransitionTo(
                        ShipmentStatus.SHIPPED)
        );
    }

    @Test
    void createdCanTransitionToCancelled() {
        assertTrue(
                ShipmentStatus.CREATED.canTransitionTo(
                        ShipmentStatus.CANCELLED)
        );
    }

    @Test
    void shippedCanTransitionToInTransit() {
        assertTrue(
                ShipmentStatus.SHIPPED.canTransitionTo(
                        ShipmentStatus.IN_TRANSIT)
        );
    }

    @Test
    void inTransitCanTransitionToDelivered() {
        assertTrue(
                ShipmentStatus.IN_TRANSIT.canTransitionTo(
                        ShipmentStatus.DELIVERED)
        );
    }

    @Test
    void deliveredCannotTransitionToCreated() {
        assertFalse(
                ShipmentStatus.DELIVERED.canTransitionTo(
                        ShipmentStatus.CREATED)
        );
    }

    @Test
    void cancelledCannotTransitionToShipped() {
        assertFalse(
                ShipmentStatus.CANCELLED.canTransitionTo(
                        ShipmentStatus.SHIPPED)
        );
    }

    @Test
    void sameStatusTransitionIsNotAllowed() {
        assertFalse(
                ShipmentStatus.CREATED.canTransitionTo(
                        ShipmentStatus.CREATED)
        );
    }

    @Test
    void nullStatusTransitionIsNotAllowed() {
        assertFalse(
                ShipmentStatus.CREATED.canTransitionTo(null)
        );
    }
}
