package com.zaalima.shipping.api.dto;

import com.zaalima.shipping.domain.ShipmentStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateShipmentStatusRequest(
        @NotNull ShipmentStatus status
) {}