package com.vinu.devices.dto;

import com.vinu.devices.entity.DeviceState;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Null;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** If {@code state} is missing, the device is created as available. */
public record CreateDeviceRequest(
        @Schema(example = "Pixel 10") @NotBlank @Size(max = 255)
        @Pattern(regexp = TextRules.STORABLE_TEXT, message = TextRules.STORABLE_TEXT_MESSAGE) String name,
        @Schema(example = "Google") @NotBlank @Size(max = 255)
        @Pattern(regexp = TextRules.STORABLE_TEXT, message = TextRules.STORABLE_TEXT_MESSAGE) String brand,
        DeviceState state,
        @Schema(hidden = true) @Null(message = "is set by the server and cannot be sent") Instant creationTime) {
}
