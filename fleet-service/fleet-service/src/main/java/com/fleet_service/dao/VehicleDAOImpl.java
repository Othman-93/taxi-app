package com.fleet_service.dao;

import com.fleet_service.entity.Vehicle;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public class VehicleDAOImpl implements VehicleDAO {
    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public Vehicle create(Vehicle vehicle) {
        entityManager.persist(vehicle);
        return vehicle;
    }

    @Override
    @Transactional
    public Optional<Vehicle> findById(Long id) {
        Vehicle vehicle = entityManager.find(Vehicle.class, id);
        return Optional.ofNullable(vehicle);
    }

    @Override
    @Transactional
    public Optional<Vehicle> findByIdForUpdate(Long id) {
        Vehicle vehicle = entityManager.find(Vehicle.class, id, LockModeType.PESSIMISTIC_WRITE);
        return Optional.ofNullable(vehicle);
    }

    @Override
    @Transactional
    public List<Vehicle> findAll() {
        return entityManager
                .createQuery("SELECT v FROM Vehicle v", Vehicle.class)
                .getResultList();
    }


}
