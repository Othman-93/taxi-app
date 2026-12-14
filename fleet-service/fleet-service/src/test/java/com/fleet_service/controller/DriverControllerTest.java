package com.fleet_service.controller;

import com.fleet_service.dao.DriverDAO;
import com.fleet_service.entity.Driver;
import com.fleet_service.entity.Shift;
import com.fleet_service.entity.Vehicle;
import com.fleet_service.service.DriverService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DriverControllerTest {

    private DriverDAO driverDAO;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        driverDAO = mock(DriverDAO.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
                new DriverController(new DriverService(driverDAO))
        ).build();
    }

    @Test
    void createDriverPersistsTheRequestedFieldsAndReturnsTheGeneratedId() throws Exception {
        when(driverDAO.create(any(Driver.class))).thenAnswer(invocation -> {
            Driver driver = invocation.getArgument(0);
            ReflectionTestUtils.setField(driver, "id", 1L);
            return driver;
        });

        mockMvc.perform(post("/api/drivers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test Driver\",\"licenseNumber\":\"LICENSE-1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Test Driver"))
                .andExpect(jsonPath("$.licenseNumber").value("LICENSE-1"))
                .andExpect(jsonPath("$.shifts").doesNotExist());
    }

    @Test
    void listDriversReturnsDtosWithoutSerializingTheShiftRelationship() throws Exception {
        when(driverDAO.findAll()).thenReturn(List.of(newDriver()));

        mockMvc.perform(get("/api/drivers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Test Driver"))
                .andExpect(jsonPath("$[0].licenseNumber").value("LICENSE-1"))
                .andExpect(jsonPath("$[0].shifts").doesNotExist());
    }

    @Test
    void listDriversReturnsAnEmptyJsonArrayWhenThereAreNoDrivers() throws Exception {
        when(driverDAO.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/drivers"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void getDriverReturnsTheRequestedDriverWithoutShifts() throws Exception {
        when(driverDAO.findById(1L)).thenReturn(Optional.of(newDriver()));

        mockMvc.perform(get("/api/drivers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Test Driver"))
                .andExpect(jsonPath("$.licenseNumber").value("LICENSE-1"))
                .andExpect(jsonPath("$.shifts").doesNotExist());
    }

    @ParameterizedTest
    @MethodSource("invalidDriverBodies")
    void createDriverRejectsInvalidInputBeforeAccessingPersistence(String body) throws Exception {
        mockMvc.perform(post("/api/drivers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(driverDAO);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "invalid"})
    void getDriverRejectsInvalidIdsBeforeAccessingPersistence(String id) throws Exception {
        mockMvc.perform(get("/api/drivers/" + id))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(driverDAO);
    }

    @Test
    void getMissingDriverReturnsNotFound() throws Exception {
        when(driverDAO.findById(1L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/drivers/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Driver not found: 1"));
    }

    @Test
    void duplicateLicenseReturnsConflictWithoutExposingDatabaseDetails() throws Exception {
        when(driverDAO.create(any(Driver.class)))
                .thenThrow(new DataIntegrityViolationException("SQL unique constraint drivers.license_number"));

        mockMvc.perform(post("/api/drivers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test Driver\",\"licenseNumber\":\"LICENSE-1\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("A driver with this license number already exists"));
    }

    private static Stream<String> invalidDriverBodies() {
        return Stream.of(
                "{}",
                "{\"name\":\"Test Driver\"}",
                "{\"licenseNumber\":\"LICENSE-1\"}",
                "{\"name\":null,\"licenseNumber\":\"LICENSE-1\"}",
                "{\"name\":\"Test Driver\",\"licenseNumber\":null}",
                "{\"name\":\" \",\"licenseNumber\":\"LICENSE-1\"}",
                "{\"name\":\"Test Driver\",\"licenseNumber\":\"\"}",
                "{\"name\":\"" + "a".repeat(101) + "\",\"licenseNumber\":\"LICENSE-1\"}",
                "{\"name\":\"Test Driver\",\"licenseNumber\":\"" + "a".repeat(51) + "\"}",
                "{"
        );
    }

    private Driver newDriver() {
        Driver driver = new Driver("Test Driver", "LICENSE-1");
        ReflectionTestUtils.setField(driver, "id", 1L);
        Vehicle vehicle = new Vehicle("ABC123", "Volvo", "V60", 4);
        driver.getShifts().add(new Shift(driver, vehicle, LocalDateTime.of(2026, 12, 14, 8, 0)));
        return driver;
    }
}
