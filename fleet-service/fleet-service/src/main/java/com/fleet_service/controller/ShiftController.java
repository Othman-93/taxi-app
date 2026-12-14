package com.fleet_service.controller;

import com.fleet_service.dto.ShiftResponse;
import com.fleet_service.dto.StartShiftRequest;
import com.fleet_service.service.ShiftService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/shifts")
public class ShiftController {

    private final ShiftService shiftService;

    public ShiftController(ShiftService shiftService) {
        this.shiftService = shiftService;
    }

    @GetMapping("/active")
    public List<ShiftResponse> getActiveShifts() {
        return shiftService.getActiveShifts().stream()
                .map(ShiftResponse::from)
                .toList();
    }

    @GetMapping
    public List<ShiftResponse> getAllShifts() {
        return shiftService.getAllShifts().stream()
                .map(ShiftResponse::from)
                .toList();
    }

    @PostMapping
    public ResponseEntity<ShiftResponse> startShift(@Valid @RequestBody StartShiftRequest request) {
        ShiftResponse shift = ShiftResponse.from(
                shiftService.startShift(request.driverId(), request.vehicleId())
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(shift);
    }

    @PatchMapping("/{shiftId}/end")
    public ShiftResponse endShift(@PathVariable("shiftId") Long shiftId) {
        return ShiftResponse.from(shiftService.endShift(shiftId));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleInvalidArgument(IllegalArgumentException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ProblemDetail handleNotFound(EntityNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleConflict(IllegalStateException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }
}
