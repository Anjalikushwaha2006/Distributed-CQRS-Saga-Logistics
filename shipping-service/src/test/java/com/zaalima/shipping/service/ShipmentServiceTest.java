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

    // Test 1: Create a shipment
    @Test
    void shouldCreateShipment() {

        ShipmentView shipment = shipmentService.createShipment(
                "ORDER-101", "Pune", "Mumbai"
        );

        assertNotNull(shipment.id());
        assertEquals("ORDER-101", shipment.orderId());
        assertEquals("Pune", shipment.origin());
        assertEquals("Mumbai", shipment.destination());
        assertEquals(ShipmentStatus.CREATED, shipment.status());
    }

    // Test 2: Get an existing shipment
    @Test
    void shouldGetExistingShipment() {

        ShipmentView created = shipmentService.createShipment(
                "ORDER-102", "Pune", "Delhi"
        );

        ShipmentView result = shipmentService.getShipment(created.id());

        assertEquals(created.id(), result.id());
        assertEquals(created.orderId(), result.orderId());
    }

    // Test 3: Handle missing shipment
    @Test
    void shouldThrowNotFoundForMissingShipment() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> shipmentService.getShipment("INVALID-ID")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    // Test 4: Get all shipments
    @Test
    void shouldGetAllShipments() {

        shipmentService.createShipment("ORDER-103", "Pune", "Mumbai");
        shipmentService.createShipment("ORDER-104", "Delhi", "Jaipur");

        List<ShipmentView> shipments = shipmentService.getAllShipments();

        assertEquals(2, shipments.size());
    }

    // Test 5: Update shipment status
    @Test
    void shouldUpdateShipmentStatus() {

        ShipmentView created = shipmentService.createShipment(
                "ORDER-105", "Pune", "Mumbai"
        );

        ShipmentView updated = shipmentService.updateStatus(
                created.id(), ShipmentStatus.SHIPPED
        );

        assertEquals(ShipmentStatus.SHIPPED, updated.status());
    }

    // Test 6: Reject invalid status transition
    @Test
    void shouldRejectInvalidStatusTransition() {

        ShipmentView created = shipmentService.createShipment(
                "ORDER-106", "Pune", "Mumbai"
        );

        shipmentService.updateStatus(created.id(), ShipmentStatus.SHIPPED);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> shipmentService.updateStatus(
                        created.id(), ShipmentStatus.DELIVERED
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    // Test 7: Handle status update for missing shipment
    @Test
    void shouldThrowNotFoundWhenUpdatingMissingShipment() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> shipmentService.updateStatus(
                        "INVALID-ID", ShipmentStatus.SHIPPED
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    // Test 8: Create shipment from Kafka event
    @Test
    void shouldCreateShipmentFromKafka() {

        ShipmentService.KafkaShipmentResult result =
                shipmentService.createShipmentFromKafkaWithResult(
                        "ORDER-KAFKA-001", "Test Customer", "PROD-001", 2
                );

        assertTrue(result.created());
        assertNotNull(result.shipment().id());
        assertEquals("ORDER-KAFKA-001", result.shipment().orderId());
        assertEquals("Test Customer", result.shipment().customerName());
        assertEquals("PROD-001", result.shipment().productId());
        assertEquals(2, result.shipment().quantity());
        assertEquals(ShipmentStatus.CREATED, result.shipment().status());
    }

    // Test 9: Prevent duplicate Kafka shipment creation
    @Test
    void shouldNotCreateDuplicateShipmentForSameKafkaOrder() {

        ShipmentService.KafkaShipmentResult first =
                shipmentService.createShipmentFromKafkaWithResult(
                        "ORDER-KAFKA-002", "Test Customer", "PROD-002", 3
                );

        ShipmentService.KafkaShipmentResult second =
                shipmentService.createShipmentFromKafkaWithResult(
                        "ORDER-KAFKA-002", "Test Customer", "PROD-002", 3
                );

        assertTrue(first.created());
        assertFalse(second.created());
        assertEquals(first.shipment().id(), second.shipment().id());
        assertEquals(1, shipmentService.getAllShipments().size());
    }

    // Test 10: Reject invalid Kafka shipment details
    @Test
    void shouldRejectInvalidKafkaShipmentDetails() {

        assertThrows(
                IllegalArgumentException.class,
                () -> shipmentService.createShipmentFromKafkaWithResult(
                        "ORDER-KAFKA-003", "", "PROD-003", 2
                )
        );

        assertTrue(shipmentService.getAllShipments().isEmpty());
    }

    // Test 11: Reject null order ID
    @Test
    void shouldRejectNullOrderId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> shipmentService.createShipmentFromKafkaWithResult(
                        null, "Test Customer", "PROD-004", 2
                )
        );
    }

    // Test 12: Reject blank order ID
    @Test
    void shouldRejectBlankOrderId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> shipmentService.createShipmentFromKafkaWithResult(
                        " ", "Test Customer", "PROD-005", 2
                )
        );
    }

    // Test 13: Reject null customer name
    @Test
    void shouldRejectNullCustomerName() {

        assertThrows(
                IllegalArgumentException.class,
                () -> shipmentService.createShipmentFromKafkaWithResult(
                        "ORDER-KAFKA-006", null, "PROD-006", 2
                )
        );
    }

    // Test 14: Reject blank product ID
    @Test
    void shouldRejectBlankProductId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> shipmentService.createShipmentFromKafkaWithResult(
                        "ORDER-KAFKA-007", "Test Customer", " ", 2
                )
        );
    }

    // Test 15: Reject zero quantity
    @Test
    void shouldRejectZeroQuantity() {

        assertThrows(
                IllegalArgumentException.class,
                () -> shipmentService.createShipmentFromKafkaWithResult(
                        "ORDER-KAFKA-008", "Test Customer", "PROD-008", 0
                )
        );
    }

    // Test 16: Reject negative quantity
    @Test
    void shouldRejectNegativeQuantity() {

        assertThrows(
                IllegalArgumentException.class,
                () -> shipmentService.createShipmentFromKafkaWithResult(
                        "ORDER-KAFKA-009", "Test Customer", "PROD-009", -1
                )
        );
    }
}