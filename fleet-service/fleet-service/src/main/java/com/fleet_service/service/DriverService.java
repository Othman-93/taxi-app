package com.fleet_service.service;

import com.fleet_service.dao.DriverDAO;
import com.fleet_service.entity.Driver;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class DriverService {

    private final DriverDAO driverDAO;

    public DriverService(DriverDAO driverDAO) {
        this.driverDAO = driverDAO;
    }

    @Transactional
    public Driver createDriver(String name, String licenseNumber) {
        return driverDAO.create(new Driver(name, licenseNumber));
    }

    public List<Driver> getAllDrivers() {
        return driverDAO.findAll();
    }

    public Driver getDriverDetails(Long driverId) {
        if (driverId == null || driverId <= 0) {
            throw new IllegalArgumentException("Driver ID must be positive");
        }

        return driverDAO.findById(driverId)
                .orElseThrow(() -> new EntityNotFoundException("Driver not found: " + driverId));
    }
}
