
package com.zaalima.shipping.service;

import com.zaalima.shipping.command.ShipmentCommand;
import com.zaalima.shipping.domain.ShipmentStatus;
import com.zaalima.shipping.query.ShipmentView;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class ShipmentService {

    private final ConcurrentMap<String, ShipmentCommand> commandStore =
            new ConcurrentHashMap<>();

    private final ConcurrentMap<String, ShipmentView> queryStore =
            new ConcurrentHashMap<>();

    public ShipmentView createShipment(
            String orderId, String origin, String destination) {

        String id = UUID.randomUUID().toString();

        ShipmentCommand command = new ShipmentCommand(
                id, orderId, origin, destination,
                ShipmentStatus.CREATED, Instant.now()
        );

        commandStore.put(id, command);

        ShipmentView view = toView(command);
        queryStore.put(id, view);

        return view;
    }

    public ShipmentView getShipment(String id) {
        ShipmentView shipment = queryStore.get(id);

        if (shipment == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Shipment not found");
        }

        return shipment;
    }

    public List<ShipmentView> getAllShipments() {
        return List.copyOf(queryStore.values());
    }

    public ShipmentView updateStatus(
            String id, ShipmentStatus newStatus) {

        ShipmentCommand updated = commandStore.compute(id, (key, current) -> {
            if (current == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Shipment not found");
            }
            if (!current.status().canTransitionTo(newStatus)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid shipment status transition: "
                                + current.status() + " -> " + newStatus
                );
            }
            return new ShipmentCommand(
                    current.id(),
                    current.orderId(),
                    current.origin(),
                    current.destination(),
                    newStatus,
                    current.createdAt()
            );
        });

        ShipmentView view = toView(updated);
        queryStore.put(id, view);

        return view;
    }

    private ShipmentView toView(ShipmentCommand command) {
        return new ShipmentView(
                command.id(),
                command.orderId(),
                command.origin(),
                command.destination(),
                command.status(),
                command.createdAt()
        );
    }
}
