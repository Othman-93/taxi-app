package com.fleet_service.dto;

import com.fleet_service.entity.Shift;
import com.fleet_service.entity.ShiftAvailability;

import java.time.LocalDateTime;

public record ShiftResponse(
        Long id,
        Long driverId,
        Long vehicleId,
        LocalDateTime startDate,
        LocalDateTime endDate,
        ShiftAvailability availability
) {
    public static ShiftResponse from(Shift shift) {
        return new ShiftResponse(
                shift.getId(),
                shift.getDriver().getId(),
                shift.getVehicle().getId(),
                shift.getStartDate(),
                shift.getEndDate(),
                shift.getAvailability()
        );
    }
}
