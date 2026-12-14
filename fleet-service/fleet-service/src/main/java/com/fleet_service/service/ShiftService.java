package com.fleet_service.service;

import com.fleet_service.dao.DriverDAO;
import com.fleet_service.dao.ShiftDAO;
import com.fleet_service.dao.VehicleDAO;
import com.fleet_service.entity.Driver;
import com.fleet_service.entity.Shift;
import com.fleet_service.entity.ShiftAvailability;
import com.fleet_service.entity.Vehicle;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ShiftService {

    private final ShiftDAO shiftDAO;
    private final DriverDAO driverDAO;
    private final VehicleDAO vehicleDAO;

    public ShiftService(ShiftDAO shiftDAO, DriverDAO driverDAO, VehicleDAO vehicleDAO) {
        this.shiftDAO = shiftDAO;
        this.driverDAO = driverDAO;
        this.vehicleDAO = vehicleDAO;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Shift startShift(Long driverId, Long vehicleId) {
        validateId(driverId, "Driver");
        validateId(vehicleId, "Vehicle");

        // Lock in a consistent order before checking for existing assignments.
        Driver driver = driverDAO.findByIdForUpdate(driverId)
                .orElseThrow(() -> new EntityNotFoundException("Driver not found: " + driverId));
        Vehicle vehicle = vehicleDAO.findByIdForUpdate(vehicleId)
                .orElseThrow(() -> new EntityNotFoundException("Vehicle not found: " + vehicleId));

        if (shiftDAO.findActiveByDriverId(driverId).isPresent()) {
            throw new IllegalStateException("Driver already has an active shift: " + driverId);
        }
        if (shiftDAO.findActiveByVehicleId(vehicleId).isPresent()) {
            throw new IllegalStateException("Vehicle already has an active shift: " + vehicleId);
        }

        return shiftDAO.create(new Shift(driver, vehicle, LocalDateTime.now()));
    }

    @Transactional
    public Shift endShift(Long shiftId) {
        Shift shift = getShiftDetails(shiftId);
        if (shift.getEndDate() != null) {
            throw new IllegalStateException("Shift has already ended: " + shiftId);
        }

        // The entity is managed in this transaction; JPA persists the end date.
        shift.setEndDate(LocalDateTime.now());
        return shift;
    }

    public List<Shift> getActiveShifts() {
        return shiftDAO.findActiveShifts();
    }

    public List<Shift> getAllShifts() {
        return shiftDAO.findAll();
    }

    public Optional<Vehicle> findActiveVehicle(Long vehicleId) {
        validateId(vehicleId, "Vehicle");

        return shiftDAO.findActiveByVehicleId(vehicleId)
                .filter(shift -> shift.getEndDate() == null)
                .filter(shift -> shift.getAvailability() == ShiftAvailability.AVAILABLE)
                .map(Shift::getVehicle);
    }

    public Shift getShiftDetails(Long shiftId) {
        validateId(shiftId, "Shift");

        return shiftDAO.findById(shiftId)
                .orElseThrow(() -> new EntityNotFoundException("Shift not found: " + shiftId));
    }

    private static void validateId(Long id, String entityName) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(entityName + " ID must be positive");
        }
    }
}
