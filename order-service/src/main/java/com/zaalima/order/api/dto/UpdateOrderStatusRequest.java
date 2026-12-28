package com.zaalima.order.api.dto;

import com.zaalima.order.domain.OrderStatus;
import jakarta.validation.constraints.NotNull;

// Status maatra varra request body
public record UpdateOrderStatusRequest(@NotNull OrderStatus status) {}
