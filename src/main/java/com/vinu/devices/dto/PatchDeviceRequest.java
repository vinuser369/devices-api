package com.vinu.devices.dto;

import com.vinu.devices.entity.DeviceState;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Null;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** A partial update: fields that are missing or null keep their current value. */
public record PatchDeviceRequest(
        @Schema(example = "Pixel 10") @Pattern(regexp = NOT_BLANK, message = "must not be blank") @Size(max = 255)
        @Pattern(regexp = TextRules.STORABLE_TEXT, message = TextRules.STORABLE_TEXT_MESSAGE) String name,
        @Schema(example = "Google") @Pattern(regexp = NOT_BLANK, message = "must not be blank") @Size(max = 255)
        @Pattern(regexp = TextRules.STORABLE_TEXT, message = TextRules.STORABLE_TEXT_MESSAGE) String brand,
        DeviceState state,
        @Schema(hidden = true) @Null(message = "is set by the server and cannot be sent") Instant creationTime) {

    /** Unlike {@code @NotBlank}, a pattern allows null, which here means "not sent". */
    private static final String NOT_BLANK = "[\\s\\S]*\\P{javaWhitespace}[\\s\\S]*";
}
