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
        Shift shift = entityManager.find(Shift.class, id);
        return Optional.ofNullable(shift);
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
}
