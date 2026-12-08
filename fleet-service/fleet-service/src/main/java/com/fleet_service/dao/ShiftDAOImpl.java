package com.fleet_service.dao;

import com.fleet_service.entity.Shift;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public class ShiftDAOImpl implements ShiftDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public Shift create(Shift shift) {
        entityManager.persist(shift);
        return shift;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Shift> findById(Long id) {
        return entityManager
                .createQuery(
                        "SELECT s FROM Shift s JOIN FETCH s.driver JOIN FETCH s.vehicle WHERE s.id = :id",
                        Shift.class
                )
                .setParameter("id", id)
                .getResultList()
                .stream()
                .findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Shift> findAll() {
        return entityManager
                .createQuery(
                        "SELECT s FROM Shift s ORDER BY s.id",
                        Shift.class
                )
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Shift> findActiveShifts() {
        return entityManager
                .createQuery(
                        "SELECT s FROM Shift s JOIN FETCH s.driver JOIN FETCH s.vehicle "
                                + "WHERE s.endDate IS NULL ORDER BY s.id",
                        Shift.class
                )
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Shift> findActiveByDriverId(Long driverId) {
        return entityManager
                .createQuery(
                        "SELECT s FROM Shift s JOIN FETCH s.driver JOIN FETCH s.vehicle "
                                + "WHERE s.driver.id = :driverId AND s.endDate IS NULL ORDER BY s.id",
                        Shift.class
                )
                .setParameter("driverId", driverId)
                .setMaxResults(1)
                .getResultList()
                .stream()
                .findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Shift> findActiveByVehicleId(Long vehicleId) {
        return entityManager
                .createQuery(
                        "SELECT s FROM Shift s JOIN FETCH s.driver JOIN FETCH s.vehicle "
                                + "WHERE s.vehicle.id = :vehicleId AND s.endDate IS NULL ORDER BY s.id",
                        Shift.class
                )
                .setParameter("vehicleId", vehicleId)
                .setMaxResults(1)
                .getResultList()
                .stream()
                .findFirst();
    }
}
