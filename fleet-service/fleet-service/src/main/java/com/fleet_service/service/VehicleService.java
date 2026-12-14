package com.fleet_service.service;

import com.fleet_service.dao.VehicleDAO;
import com.fleet_service.entity.Vehicle;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class VehicleService {

    private final VehicleDAO vehicleDAO;

    public VehicleService(VehicleDAO vehicleDAO) {
        this.vehicleDAO = vehicleDAO;
    }

    @Transactional
    public Vehicle createVehicle(String plateNumber, String make, String model, int passengerCapacity) {
        return vehicleDAO.create(new Vehicle(plateNumber, make, model, passengerCapacity));
    }

    public List<Vehicle> getAllVehicles() {
        return vehicleDAO.findAll();
    }

    public Vehicle getVehicleDetails(Long vehicleId) {
        if (vehicleId == null || vehicleId <= 0) {
            throw new IllegalArgumentException("Vehicle ID must be positive");
        }

        return vehicleDAO.findById(vehicleId)
                .orElseThrow(() -> new EntityNotFoundException("Vehicle not found: " + vehicleId));
    }
}
