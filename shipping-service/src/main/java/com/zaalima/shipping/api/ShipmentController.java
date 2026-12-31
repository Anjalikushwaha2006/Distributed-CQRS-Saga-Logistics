package com.zaalima.shipping.api;

import com.zaalima.shipping.api.dto.CreateShipmentRequest;
import com.zaalima.shipping.api.dto.UpdateShipmentStatusRequest;
import com.zaalima.shipping.event.ShippingEventPublisher;
import com.zaalima.shipping.query.ShipmentView;
import com.zaalima.shipping.service.ShipmentService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/shipments")
public class ShipmentController {

    private final ShipmentService shipmentService;
    private final ShippingEventPublisher eventPublisher;

    public ShipmentController(
            ShipmentService shipmentService,
            ShippingEventPublisher eventPublisher) {
        this.shipmentService = shipmentService;
        this.eventPublisher = eventPublisher;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentView createShipment(
            @Valid @RequestBody CreateShipmentRequest request) {

        return shipmentService.createShipment(
                request.orderId(),
                request.origin(),
                request.destination()
        );
    }

    @GetMapping("/{id}")
    public ShipmentView getShipment(@PathVariable String id) {
        return shipmentService.getShipment(id);
    }

    @GetMapping
    public List<ShipmentView> getAllShipments() {
        return shipmentService.getAllShipments();
    }

    @PatchMapping("/{id}/status")
    public ShipmentView updateStatus(
            @PathVariable String id,
            @Valid @RequestBody UpdateShipmentStatusRequest request) {

        ShipmentView updatedShipment =
                shipmentService.updateStatus(id, request.status());

        eventPublisher.publishShipmentStatusChanged(updatedShipment);

        return updatedShipment;
    }
}