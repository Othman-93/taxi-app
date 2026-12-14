package com.fleet_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDriverRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 50) String licenseNumber
) {
}
