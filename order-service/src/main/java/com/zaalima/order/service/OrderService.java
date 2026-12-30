package com.zaalima.order.service;

import com.zaalima.order.api.dto.CreateOrderRequest;
import com.zaalima.order.command.OrderCommand;
import com.zaalima.order.domain.OrderStatus;
import com.zaalima.order.query.OrderView;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.zaalima.order.event.EventTypes;
import com.zaalima.order.kafka.SagaPublisher;
import com.zaalima.order.store.EventStore;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {

    // Sends saga commands to Kafka
    private final SagaPublisher publisher;
    // Durable, append-only store for all commands
    private final EventStore eventStore;

    public OrderService(SagaPublisher publisher, EventStore eventStore) {
        this.publisher = publisher;
        this.eventStore = eventStore;
        // Rebuild the in-memory state by replaying the stored events
        for (OrderCommand stored : eventStore.readAll()) {
            commandLog.add(stored);
            project(stored);
        }
    }

    // WRITE store: append-only log of all commands
    private final List<OrderCommand> commandLog = new CopyOnWriteArrayList<>();
    // READ store: latest view of each order
    private final Map<String, OrderView> readStore = new ConcurrentHashMap<>();

    public OrderView createOrder(CreateOrderRequest request) {
        String id = UUID.randomUUID().toString();
        OrderCommand command = new OrderCommand(id, request.customerName(),
                request.productId(), request.quantity(), OrderStatus.CREATED, Instant.now());
        eventStore.append(command);
        commandLog.add(command);
        OrderView view = project(command);
        // Start the saga: ask Inventory to reserve the stock
        publisher.publish(EventTypes.RESERVE_STOCK, id,
                Map.of("productId", request.productId(), "quantity", request.quantity()));
        return view;
    }

    public OrderView updateStatus(String id, OrderStatus status) {
        OrderView current = getOrder(id);
        OrderCommand command = new OrderCommand(id, current.customerName(),
                current.productId(), current.quantity(), status, Instant.now());
        eventStore.append(command);
        commandLog.add(command);
        return project(command);
    }

    public OrderView getOrder(String id) {
        OrderView view = readStore.get(id);
        if (view == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + id);
        }
        return view;
    }

    public List<OrderView> listOrders() {
        return readStore.values().stream()
                .sorted(Comparator.comparing(OrderView::updatedAt))
                .toList();
    }

    public List<OrderCommand> listCommands() {
        return List.copyOf(commandLog);
    }

    // Stores the command as a read view (CQRS projection)
    private OrderView project(OrderCommand c) {
        OrderView view = new OrderView(c.id(), c.customerName(), c.productId(),
                c.quantity(), c.status(), c.createdAt());
        readStore.put(c.id(), view);
        return view;
    }
}
