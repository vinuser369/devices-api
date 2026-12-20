package com.vinu.devices.dto;

import com.vinu.devices.entity.DeviceState;
import jakarta.validation.constraints.Null;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** A partial update: fields that are missing or null keep their current value. */
public record PatchDeviceRequest(
        @Pattern(regexp = NOT_BLANK, message = "must not be blank") @Size(max = 255) String name,
        @Pattern(regexp = NOT_BLANK, message = "must not be blank") @Size(max = 255) String brand,
        DeviceState state,
        @Null(message = "is set by the server and cannot be sent") Instant creationTime) {

    /** Unlike {@code @NotBlank}, a pattern allows null, which here means "not sent". */
    private static final String NOT_BLANK = "[\\s\\S]*\\S[\\s\\S]*";
}
