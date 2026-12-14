package com.fleet_service.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StartShiftRequest(
        @NotNull @Positive Long driverId,
        @NotNull @Positive Long vehicleId
) {
}
