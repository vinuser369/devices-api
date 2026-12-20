package com.vinu.devices.dto;

import com.vinu.devices.entity.DeviceState;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** A full update: every field replaces the current value. */
public record UpdateDeviceRequest(
        @Schema(example = "Pixel 10") @NotBlank @Size(max = 255) String name,
        @Schema(example = "Google") @NotBlank @Size(max = 255) String brand,
        @NotNull DeviceState state,
        @Schema(hidden = true) @Null(message = "is set by the server and cannot be sent") Instant creationTime) {
}
