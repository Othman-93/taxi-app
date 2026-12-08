package com.fleet_service.dao;

import com.fleet_service.entity.Vehicle;

import java.util.List;
import java.util.Optional;

public interface VehicleDAO {

    Vehicle create(Vehicle vehicle);

    Optional<Vehicle> findById(Long id);

    Optional<Vehicle> findByIdForUpdate(Long id);

    List<Vehicle> findAll();
}
