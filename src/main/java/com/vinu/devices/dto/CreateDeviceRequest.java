package com.vinu.devices.dto;

import com.vinu.devices.entity.DeviceState;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Null;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** If {@code state} is missing, the device is created as available. */
public record CreateDeviceRequest(
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Size(max = 255) String brand,
        DeviceState state,
        @Null(message = "is set by the server and cannot be sent") Instant creationTime) {
}
