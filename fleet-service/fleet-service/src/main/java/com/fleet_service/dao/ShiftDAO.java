package com.fleet_service.dao;

import com.fleet_service.entity.Shift;

import java.util.List;
import java.util.Optional;

public interface ShiftDAO {

    Shift create(Shift shift);

    Optional<Shift> findById(Long id);

    List<Shift> findAll();
}
