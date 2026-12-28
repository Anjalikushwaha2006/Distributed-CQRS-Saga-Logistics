
package com.zaalima.shipping.service;

import com.zaalima.shipping.domain.ShipmentStatus;
import com.zaalima.shipping.query.ShipmentView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ShipmentServiceTest {

    private ShipmentService shipmentService;

    @BeforeEach
    void setUp() {
        shipmentService = new ShipmentService();
    }

    @Test
    void shouldCreateShipment() {
        ShipmentView shipment = shipmentService.createShipment(
                "ORDER-101",
                "Pune",
                "Mumbai"
        );

        assertNotNull(shipment.id());
        assertEquals("ORDER-101", shipment.orderId());
        assertEquals("Pune", shipment.origin());
        assertEquals("Mumbai", shipment.destination());
        assertEquals(ShipmentStatus.CREATED, shipment.status());
    }

    @Test
    void shouldGetExistingShipment() {
        ShipmentView created = shipmentService.createShipment(
                "ORDER-102",
                "Pune",
                "Delhi"
        );

        ShipmentView result =
                shipmentService.getShipment(created.id());

        assertEquals(created.id(), result.id());
        assertEquals(created.orderId(), result.orderId());
    }

    @Test
    void shouldThrowNotFoundForMissingShipment() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> shipmentService.getShipment("INVALID-ID")
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );
    }

    @Test
    void shouldGetAllShipments() {
        shipmentService.createShipment(
                "ORDER-103", "Pune", "Mumbai");

        shipmentService.createShipment(
                "ORDER-104", "Delhi", "Jaipur");

        List<ShipmentView> shipments =
                shipmentService.getAllShipments();

        assertEquals(2, shipments.size());
    }

    @Test
    void shouldUpdateShipmentStatus() {
        ShipmentView created = shipmentService.createShipment(
                "ORDER-105", "Pune", "Mumbai");

        ShipmentView updated = shipmentService.updateStatus(
                created.id(),
                ShipmentStatus.SHIPPED
        );

        assertEquals(
                ShipmentStatus.SHIPPED,
                updated.status()
        );
    }

    @Test
    void shouldRejectInvalidStatusTransition() {
        ShipmentView created = shipmentService.createShipment(
                "ORDER-106", "Pune", "Mumbai");

        shipmentService.updateStatus(
                created.id(),
                ShipmentStatus.SHIPPED
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> shipmentService.updateStatus(
                        created.id(),
                        ShipmentStatus.DELIVERED
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );
    }

    @Test
    void shouldThrowNotFoundWhenUpdatingMissingShipment() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> shipmentService.updateStatus(
                        "INVALID-ID",
                        ShipmentStatus.SHIPPED
                )
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );
    }
}
