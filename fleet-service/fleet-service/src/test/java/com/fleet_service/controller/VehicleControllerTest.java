package com.fleet_service.controller;

import com.fleet_service.dao.VehicleDAO;
import com.fleet_service.entity.Vehicle;
import com.fleet_service.service.VehicleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class VehicleControllerTest {

    private VehicleDAO vehicleDAO;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        vehicleDAO = mock(VehicleDAO.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
                new VehicleController(new VehicleService(vehicleDAO))
        ).build();
    }

    @Test
    void createVehiclePersistsTheRequestedFieldsAndReturnsTheGeneratedId() throws Exception {
        when(vehicleDAO.create(any(Vehicle.class))).thenAnswer(invocation -> {
            Vehicle vehicle = invocation.getArgument(0);
            ReflectionTestUtils.setField(vehicle, "id", 2L);
            return vehicle;
        });

        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson("ABC123", "Volvo", "V60", "4")))
                .andExpect(status().isCreated())
                .andExpect(content().json("""
                        {"id":2,"plateNumber":"ABC123","make":"Volvo","model":"V60","passengerCapacity":4}
                        """));

        ArgumentCaptor<Vehicle> savedVehicle = ArgumentCaptor.forClass(Vehicle.class);
        verify(vehicleDAO).create(savedVehicle.capture());
        assertEquals("ABC123", savedVehicle.getValue().getPlateNumber());
        assertEquals("Volvo", savedVehicle.getValue().getMake());
        assertEquals("V60", savedVehicle.getValue().getModel());
        assertEquals(4, savedVehicle.getValue().getPassengerCapacity());
    }

    @Test
    void getAllVehiclesReturnsVehicleResponses() throws Exception {
        when(vehicleDAO.findAll()).thenReturn(List.of(newVehicle()));

        mockMvc.perform(get("/api/vehicles"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [{"id":2,"plateNumber":"ABC123","make":"Volvo","model":"V60","passengerCapacity":4}]
                        """));
    }

    @Test
    void getAllVehiclesReturnsAnEmptyJsonArrayWhenNoneExist() throws Exception {
        when(vehicleDAO.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/vehicles"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void getVehicleDetailsReturnsTheRequestedVehicle() throws Exception {
        when(vehicleDAO.findById(2L)).thenReturn(Optional.of(newVehicle()));

        mockMvc.perform(get("/api/vehicles/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.plateNumber").value("ABC123"))
                .andExpect(jsonPath("$.make").value("Volvo"))
                .andExpect(jsonPath("$.model").value("V60"))
                .andExpect(jsonPath("$.passengerCapacity").value(4));
    }

    @Test
    void missingVehicleReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/vehicles/2"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Vehicle not found: 2"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "invalid"})
    void invalidVehicleIdsAreRejectedBeforeAccessingPersistence(String id) throws Exception {
        mockMvc.perform(get("/api/vehicles/" + id))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(vehicleDAO);
    }

    @ParameterizedTest
    @MethodSource("invalidVehicleBodies")
    void invalidVehicleBodiesAreRejectedBeforeAccessingPersistence(String body) throws Exception {
        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(vehicleDAO);
    }

    @Test
    void maximumFieldLengthsAndMinimumCapacityAreAccepted() throws Exception {
        when(vehicleDAO.create(any(Vehicle.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson("ABC123", "M".repeat(50), "N".repeat(50), "1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.passengerCapacity").value(1));
    }

    @Test
    void duplicatePlateReturnsConflictWithoutExposingPersistenceDetails() throws Exception {
        when(vehicleDAO.create(any(Vehicle.class)))
                .thenThrow(new DataIntegrityViolationException("SQL constraint details"));

        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson("ABC123", "Volvo", "V60", "4")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("A vehicle with this plate number already exists"));
    }

    private static Stream<String> invalidVehicleBodies() {
        return Stream.of(
                "{}",
                "{",
                "{\"plateNumber\":\"ABC123\",\"make\":\"Volvo\",\"model\":\"V60\"}",
                "{\"make\":\"Volvo\",\"model\":\"V60\",\"passengerCapacity\":4}",
                "{\"plateNumber\":\"ABC123\",\"model\":\"V60\",\"passengerCapacity\":4}",
                "{\"plateNumber\":\"ABC123\",\"make\":\"Volvo\",\"passengerCapacity\":4}",
                vehicleJson(" ", "Volvo", "V60", "4"),
                vehicleJson("ABC1234", "Volvo", "V60", "4"),
                vehicleJson("ABC123", " ", "V60", "4"),
                vehicleJson("ABC123", "M".repeat(51), "V60", "4"),
                vehicleJson("ABC123", "Volvo", " ", "4"),
                vehicleJson("ABC123", "Volvo", "N".repeat(51), "4"),
                vehicleJson("ABC123", "Volvo", "V60", "null"),
                vehicleJson("ABC123", "Volvo", "V60", "0"),
                vehicleJson("ABC123", "Volvo", "V60", "-1"),
                vehicleJson("ABC123", "Volvo", "V60", "\"invalid\"")
        );
    }

    private static String vehicleJson(String plateNumber, String make, String model, String capacity) {
        return """
                {"plateNumber":"%s","make":"%s","model":"%s","passengerCapacity":%s}
                """.formatted(plateNumber, make, model, capacity);
    }

    private static Vehicle newVehicle() {
        Vehicle vehicle = new Vehicle("ABC123", "Volvo", "V60", 4);
        ReflectionTestUtils.setField(vehicle, "id", 2L);
        return vehicle;
    }
}
