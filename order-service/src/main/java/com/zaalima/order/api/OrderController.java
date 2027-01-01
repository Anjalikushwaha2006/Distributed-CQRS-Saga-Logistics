package com.zaalima.order.api;

import com.zaalima.order.api.dto.CreateOrderRequest;
import com.zaalima.order.api.dto.UpdateOrderStatusRequest;
import com.zaalima.order.command.OrderCommand;
import com.zaalima.order.query.OrderView;
import com.zaalima.order.service.OrderService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderView create(@Valid @RequestBody CreateOrderRequest request) {
        return service.createOrder(request);
    }

    @GetMapping("/{id}")
    public OrderView get(@PathVariable String id) {
        return service.getOrder(id);
    }

    @GetMapping
    public List<OrderView> list() {
        return service.listOrders();
    }

    @PutMapping("/{id}/status")
    public OrderView updateStatus(@PathVariable String id,
                                  @Valid @RequestBody UpdateOrderStatusRequest request) {
        return service.updateStatus(id, request.status());
    }

    @GetMapping("/commands")
    public List<OrderCommand> commands() {
        return service.listCommands();
    }
}
