package com.vinu.devices.dto;

import com.vinu.devices.entity.Device;
import com.vinu.devices.entity.DeviceState;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * A device as clients see it. The entity is never returned directly, so internal fields such as the version stay
 * hidden.
 */
public record DeviceResponse(UUID id, @Schema(example = "Pixel 10") String name, @Schema(example = "Google") String brand, DeviceState state, Instant creationTime) {

    public static DeviceResponse from(Device device) {
        return new DeviceResponse(
                device.getId(), device.getName(), device.getBrand(), device.getState(), device.getCreationTime());
    }
}
