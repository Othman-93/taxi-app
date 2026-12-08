package com.fleet_service.dao;

import com.fleet_service.entity.Driver;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public class DriverDAOImpl implements DriverDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public Driver create(Driver driver) {
        entityManager.persist(driver);
        return driver;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Driver> findById(Long id) {
        Driver driver = entityManager.find(Driver.class, id);
        return Optional.ofNullable(driver);
    }

    @Override
    @Transactional
    public Optional<Driver> findByIdForUpdate(Long id) {
        Driver driver = entityManager.find(Driver.class, id, LockModeType.PESSIMISTIC_WRITE);
        return Optional.ofNullable(driver);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Driver> findAll() {
        return entityManager
                .createQuery(
                        "SELECT d FROM Driver d ORDER BY d.id",
                        Driver.class
                )
                .getResultList();
    }
}
