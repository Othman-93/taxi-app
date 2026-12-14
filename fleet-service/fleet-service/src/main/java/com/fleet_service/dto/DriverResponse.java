package com.fleet_service.dto;

import com.fleet_service.entity.Driver;

public record DriverResponse(
        Long id,
        String name,
        String licenseNumber
) {
    public static DriverResponse from(Driver driver) {
        return new DriverResponse(driver.getId(), driver.getName(), driver.getLicenseNumber());
    }
}
