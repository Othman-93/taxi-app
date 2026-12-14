package com.fleet_service.controller;

import com.fleet_service.entity.Driver;
import com.fleet_service.entity.Shift;
import com.fleet_service.entity.ShiftAvailability;
import com.fleet_service.entity.Vehicle;
import com.fleet_service.service.ShiftService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ShiftControllerTest {

    private ShiftService shiftService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        shiftService = mock(ShiftService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new ShiftController(shiftService)).build();
    }

    @Test
    void getAllShiftsReturnsActiveAndEndedShiftsWithoutSerializingEntityRelationships() throws Exception {
        Shift activeShift = newShift(3L);
        Shift endedShift = newShift(4L);
        endedShift.setEndDate(LocalDateTime.of(2026, 12, 9, 10, 0));
        when(shiftService.getAllShifts()).thenReturn(List.of(activeShift, endedShift));

        mockMvc.perform(get("/api/shifts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(3))
                .andExpect(jsonPath("$[0].driverId").value(1))
                .andExpect(jsonPath("$[0].vehicleId").value(2))
                .andExpect(jsonPath("$[0].startDate").value(startsWith("2026-12-09T08:00")))
                .andExpect(jsonPath("$[0].endDate").isEmpty())
                .andExpect(jsonPath("$[0].availability").value("AVAILABLE"))
                .andExpect(jsonPath("$[0].driver").doesNotExist())
                .andExpect(jsonPath("$[0].vehicle").doesNotExist())
                .andExpect(jsonPath("$[1].id").value(4))
                .andExpect(jsonPath("$[1].endDate").value(startsWith("2026-12-09T10:00")));
    }

    @Test
    void getActiveShiftsUsesTheActiveShiftQueryAndPreservesAvailability() throws Exception {
        Shift activeShift = newShift(3L);
        activeShift.setAvailability(ShiftAvailability.BUSY);
        when(shiftService.getActiveShifts()).thenReturn(List.of(activeShift));

        mockMvc.perform(get("/api/shifts/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(3))
                .andExpect(jsonPath("$[0].availability").value("BUSY"))
                .andExpect(jsonPath("$[0].endDate").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/shifts", "/api/shifts/active"})
    void emptyShiftListsReturnAnEmptyJsonArray(String path) throws Exception {
        when(shiftService.getAllShifts()).thenReturn(List.of());
        when(shiftService.getActiveShifts()).thenReturn(List.of());

        mockMvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void postShiftCreatesAShiftUsingTheRequestedDriverAndVehicle() throws Exception {
        when(shiftService.startShift(1L, 2L)).thenReturn(newShift(3L));

        mockMvc.perform(post("/api/shifts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"driverId\":1,\"vehicleId\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.driverId").value(1))
                .andExpect(jsonPath("$.vehicleId").value(2))
                .andExpect(jsonPath("$.availability").value("AVAILABLE"))
                .andExpect(jsonPath("$.endDate").isEmpty());
    }

    @Test
    void patchEndShiftReturnsTheUpdatedShiftWithoutARequestBody() throws Exception {
        Shift endedShift = newShift(3L);
        endedShift.setEndDate(LocalDateTime.of(2026, 12, 9, 10, 0));
        when(shiftService.endShift(3L)).thenReturn(endedShift);

        mockMvc.perform(patch("/api/shifts/3/end"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.endDate").value(startsWith("2026-12-09T10:00")));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"vehicleId\":2}",
            "{\"driverId\":1}",
            "{\"driverId\":null,\"vehicleId\":2}",
            "{\"driverId\":0,\"vehicleId\":2}",
            "{\"driverId\":1,\"vehicleId\":-2}",
            "{\"driverId\":\"invalid\",\"vehicleId\":2}",
            "{"
    })
    void postShiftRejectsInvalidIdsAndMalformedJsonBeforeCallingTheService(String body) throws Exception {
        mockMvc.perform(post("/api/shifts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(shiftService);
    }

    @Test
    void endShiftRejectsANonnumericShiftIdBeforeCallingTheService() throws Exception {
        mockMvc.perform(patch("/api/shifts/invalid/end"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(shiftService);
    }

    @Test
    void invalidShiftIdsReturnBadRequestWithTheServiceMessage() throws Exception {
        when(shiftService.endShift(-1L)).thenThrow(new IllegalArgumentException("Shift ID must be positive"));

        mockMvc.perform(patch("/api/shifts/-1/end"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Shift ID must be positive"));
    }

    @Test
    void endingAMissingShiftReturnsNotFound() throws Exception {
        when(shiftService.endShift(3L)).thenThrow(new EntityNotFoundException("Shift not found: 3"));

        mockMvc.perform(patch("/api/shifts/3/end"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Shift not found: 3"));
    }

    @Test
    void startingAShiftWithAMissingDriverReturnsNotFound() throws Exception {
        when(shiftService.startShift(1L, 2L)).thenThrow(new EntityNotFoundException("Driver not found: 1"));

        mockMvc.perform(post("/api/shifts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"driverId\":1,\"vehicleId\":2}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Driver not found: 1"));
    }

    @Test
    void startingADuplicateActiveShiftReturnsConflict() throws Exception {
        when(shiftService.startShift(1L, 2L))
                .thenThrow(new IllegalStateException("Driver already has an active shift: 1"));

        mockMvc.perform(post("/api/shifts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"driverId\":1,\"vehicleId\":2}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Driver already has an active shift: 1"));
    }

    @Test
    void endingAnAlreadyEndedShiftReturnsConflict() throws Exception {
        when(shiftService.endShift(3L)).thenThrow(new IllegalStateException("Shift has already ended: 3"));

        mockMvc.perform(patch("/api/shifts/3/end"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Shift has already ended: 3"));
    }

    private Shift newShift(Long shiftId) {
        Driver driver = new Driver("Test Driver", "LICENSE-1");
        Vehicle vehicle = new Vehicle("ABC123", "Volvo", "V60", 4);
        ReflectionTestUtils.setField(driver, "id", 1L);
        ReflectionTestUtils.setField(vehicle, "id", 2L);
        Shift shift = new Shift(driver, vehicle, LocalDateTime.of(2026, 12, 9, 8, 0));
        ReflectionTestUtils.setField(shift, "id", shiftId);
        // A real bidirectional relationship would recurse if entities were serialized directly.
        driver.getShifts().add(shift);
        return shift;
    }
}
