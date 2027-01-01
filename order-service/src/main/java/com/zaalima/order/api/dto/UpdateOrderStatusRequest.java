package com.zaalima.order.api.dto;

import com.zaalima.order.domain.OrderStatus;
import jakarta.validation.constraints.NotNull;

// Request body for updating an order status
public record UpdateOrderStatusRequest(@NotNull OrderStatus status) {}
