package com.fleet_service.dao;


import com.fleet_service.entity.Driver;

import java.util.List;
import java.util.Optional;

public interface DriverDAO {

    Driver create(Driver driver);

    Optional<Driver> findById(Long id);

    Optional<Driver> findByIdForUpdate(Long id);

    List<Driver> findAll();
}
