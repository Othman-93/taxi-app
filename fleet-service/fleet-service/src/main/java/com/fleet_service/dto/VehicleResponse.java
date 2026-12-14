package com.fleet_service.dto;

import com.fleet_service.entity.Vehicle;

public record VehicleResponse(
        Long id,
        String plateNumber,
        String make,
        String model,
        int passengerCapacity
) {
    public static VehicleResponse from(Vehicle vehicle) {
        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getPlateNumber(),
                vehicle.getMake(),
                vehicle.getModel(),
                vehicle.getPassengerCapacity()
        );
    }
}
