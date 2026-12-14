package com.fleet_service.service;

import com.fleet_service.dao.DriverDAO;
import com.fleet_service.dao.ShiftDAO;
import com.fleet_service.dao.VehicleDAO;
import com.fleet_service.entity.Driver;
import com.fleet_service.entity.Shift;
import com.fleet_service.entity.ShiftAvailability;
import com.fleet_service.entity.Vehicle;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ShiftServiceTest {

    private static final Long DRIVER_ID = 1L;
    private static final Long VEHICLE_ID = 2L;
    private static final Long SHIFT_ID = 3L;

    private ShiftDAO shiftDAO;
    private DriverDAO driverDAO;
    private VehicleDAO vehicleDAO;
    private ShiftService shiftService;
    private Driver driver;
    private Vehicle vehicle;

    @BeforeEach
    void setUp() {
        shiftDAO = mock(ShiftDAO.class);
        driverDAO = mock(DriverDAO.class);
        vehicleDAO = mock(VehicleDAO.class);
        shiftService = new ShiftService(shiftDAO, driverDAO, vehicleDAO);
        driver = new Driver("Test Driver", "LICENSE-1");
        vehicle = new Vehicle("ABC123", "Volvo", "V60", 4);
    }

    @Test
    void startShiftCreatesAnAvailableShiftForTheRequestedDriverAndVehicle() {
        arrangeDriverAndVehicle();
        when(shiftDAO.create(any(Shift.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Shift shift = shiftService.startShift(DRIVER_ID, VEHICLE_ID);

        assertSame(driver, shift.getDriver());
        assertSame(vehicle, shift.getVehicle());
        assertNotNull(shift.getStartDate());
        assertNull(shift.getEndDate());
        assertEquals(ShiftAvailability.AVAILABLE, shift.getAvailability());
        InOrder persistence = inOrder(driverDAO, vehicleDAO, shiftDAO);
        persistence.verify(driverDAO).findByIdForUpdate(DRIVER_ID);
        persistence.verify(vehicleDAO).findByIdForUpdate(VEHICLE_ID);
        persistence.verify(shiftDAO).findActiveByDriverId(DRIVER_ID);
        persistence.verify(shiftDAO).findActiveByVehicleId(VEHICLE_ID);
        persistence.verify(shiftDAO).create(shift);
    }

    @Test
    void startShiftRejectsAMissingDriver() {
        assertThrows(EntityNotFoundException.class,
                () -> shiftService.startShift(DRIVER_ID, VEHICLE_ID));

        verify(shiftDAO, never()).create(any(Shift.class));
    }

    @Test
    void startShiftRejectsAMissingVehicle() {
        when(driverDAO.findByIdForUpdate(DRIVER_ID)).thenReturn(Optional.of(driver));

        assertThrows(EntityNotFoundException.class,
                () -> shiftService.startShift(DRIVER_ID, VEHICLE_ID));

        verify(shiftDAO, never()).create(any(Shift.class));
    }

    @Test
    void startShiftRejectsADriverWhoAlreadyHasAnActiveShift() {
        arrangeDriverAndVehicle();
        when(shiftDAO.findActiveByDriverId(DRIVER_ID)).thenReturn(Optional.of(newShift()));

        assertThrows(IllegalStateException.class,
                () -> shiftService.startShift(DRIVER_ID, VEHICLE_ID));

        verify(shiftDAO, never()).create(any(Shift.class));
    }

    @Test
    void startShiftRejectsAVehicleThatAlreadyHasAnActiveShift() {
        arrangeDriverAndVehicle();
        when(shiftDAO.findActiveByVehicleId(VEHICLE_ID)).thenReturn(Optional.of(newShift()));

        assertThrows(IllegalStateException.class,
                () -> shiftService.startShift(DRIVER_ID, VEHICLE_ID));

        verify(shiftDAO, never()).create(any(Shift.class));
    }

    @ParameterizedTest
    @EnumSource(ShiftAvailability.class)
    void endShiftRecordsTheEndAndPreservesTheLastAvailability(ShiftAvailability availability) {
        Shift shift = newShift();
        shift.setAvailability(availability);
        when(shiftDAO.findById(SHIFT_ID)).thenReturn(Optional.of(shift));

        Shift endedShift = shiftService.endShift(SHIFT_ID);

        assertSame(shift, endedShift);
        assertNotNull(endedShift.getEndDate());
        assertFalse(endedShift.getEndDate().isBefore(endedShift.getStartDate()));
        assertEquals(availability, endedShift.getAvailability());
    }

    @Test
    void endShiftRejectsAMissingShift() {
        assertThrows(EntityNotFoundException.class, () -> shiftService.endShift(SHIFT_ID));
    }

    @Test
    void endShiftDoesNotOverwriteAnExistingEndDate() {
        Shift shift = newShift();
        LocalDateTime originalEndDate = LocalDateTime.now().minusMinutes(5);
        shift.setEndDate(originalEndDate);
        when(shiftDAO.findById(SHIFT_ID)).thenReturn(Optional.of(shift));

        assertThrows(IllegalStateException.class, () -> shiftService.endShift(SHIFT_ID));

        assertEquals(originalEndDate, shift.getEndDate());
    }

    @Test
    void getAllShiftsIncludesActiveAndHistoricalShifts() {
        Shift activeShift = newShift();
        Shift endedShift = newShift();
        endedShift.setEndDate(LocalDateTime.now().minusMinutes(5));
        List<Shift> allShifts = List.of(activeShift, endedShift);
        when(shiftDAO.findAll()).thenReturn(allShifts);

        assertEquals(allShifts, shiftService.getAllShifts());
    }

    @Test
    void getActiveShiftsIncludesActiveShiftsWithEveryAvailability() {
        List<Shift> activeShifts = List.of(ShiftAvailability.values()).stream()
                .map(availability -> {
                    Shift shift = newShift();
                    shift.setAvailability(availability);
                    return shift;
                })
                .toList();
        when(shiftDAO.findActiveShifts()).thenReturn(activeShifts);

        assertEquals(activeShifts, shiftService.getActiveShifts());
    }

    @Test
    void findActiveVehicleReturnsAnAvailableVehicleOnAnActiveShift() {
        when(shiftDAO.findActiveByVehicleId(VEHICLE_ID)).thenReturn(Optional.of(newShift()));

        assertEquals(Optional.of(vehicle), shiftService.findActiveVehicle(VEHICLE_ID));
    }

    @ParameterizedTest
    @EnumSource(value = ShiftAvailability.class, names = {"ON_BREAK", "RESERVED", "BUSY"})
    void findActiveVehicleExcludesUnavailableVehicles(ShiftAvailability availability) {
        Shift shift = newShift();
        shift.setAvailability(availability);
        when(shiftDAO.findActiveByVehicleId(VEHICLE_ID)).thenReturn(Optional.of(shift));

        assertTrue(shiftService.findActiveVehicle(VEHICLE_ID).isEmpty());
    }

    @Test
    void findActiveVehicleExcludesEndedShiftsEvenWhenTheirLastStatusWasAvailable() {
        Shift shift = newShift();
        shift.setEndDate(LocalDateTime.now().minusMinutes(5));
        when(shiftDAO.findActiveByVehicleId(VEHICLE_ID)).thenReturn(Optional.of(shift));

        assertTrue(shiftService.findActiveVehicle(VEHICLE_ID).isEmpty());
    }

    @Test
    void findActiveVehicleReturnsEmptyWhenThereIsNoActiveShift() {
        assertTrue(shiftService.findActiveVehicle(VEHICLE_ID).isEmpty());
    }

    @Test
    void getShiftDetailsReturnsHistoricalShiftDetails() {
        Shift shift = newShift();
        shift.setEndDate(LocalDateTime.now().minusMinutes(5));
        when(shiftDAO.findById(SHIFT_ID)).thenReturn(Optional.of(shift));

        assertSame(shift, shiftService.getShiftDetails(SHIFT_ID));
    }

    @Test
    void getShiftDetailsRejectsAMissingShift() {
        assertThrows(EntityNotFoundException.class, () -> shiftService.getShiftDetails(SHIFT_ID));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1})
    void invalidIdsAreRejectedBeforeAccessingPersistence(Long invalidId) {
        assertThrows(IllegalArgumentException.class,
                () -> shiftService.startShift(invalidId, VEHICLE_ID));
        assertThrows(IllegalArgumentException.class,
                () -> shiftService.startShift(DRIVER_ID, invalidId));
        assertThrows(IllegalArgumentException.class, () -> shiftService.endShift(invalidId));
        assertThrows(IllegalArgumentException.class, () -> shiftService.findActiveVehicle(invalidId));
        assertThrows(IllegalArgumentException.class, () -> shiftService.getShiftDetails(invalidId));

        verifyNoInteractions(shiftDAO, driverDAO, vehicleDAO);
    }

    private void arrangeDriverAndVehicle() {
        when(driverDAO.findByIdForUpdate(DRIVER_ID)).thenReturn(Optional.of(driver));
        when(vehicleDAO.findByIdForUpdate(VEHICLE_ID)).thenReturn(Optional.of(vehicle));
    }

    private Shift newShift() {
        return new Shift(driver, vehicle, LocalDateTime.now().minusHours(1));
    }
}
