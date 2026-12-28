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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {

    // WRITE store: ella commands-um log-aa
    private final List<OrderCommand> commandLog = new CopyOnWriteArrayList<>();
    // READ store: ovvoru order-oda latest view
    private final Map<String, OrderView> readStore = new ConcurrentHashMap<>();

    public OrderView createOrder(CreateOrderRequest request) {
        String id = UUID.randomUUID().toString();
        OrderCommand command = new OrderCommand(id, request.customerName(),
                request.productId(), request.quantity(), OrderStatus.CREATED, Instant.now());
        commandLog.add(command);
        return project(command);
    }

    public OrderView updateStatus(String id, OrderStatus status) {
        OrderView current = getOrder(id);
        OrderCommand command = new OrderCommand(id, current.customerName(),
                current.productId(), current.quantity(), status, Instant.now());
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

    // Command-ai read view-aa maatri store pannum (CQRS projection)
    private OrderView project(OrderCommand c) {
        OrderView view = new OrderView(c.id(), c.customerName(), c.productId(),
                c.quantity(), c.status(), c.createdAt());
        readStore.put(c.id(), view);
        return view;
    }
}
