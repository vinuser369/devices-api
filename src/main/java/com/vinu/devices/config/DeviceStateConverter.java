package com.vinu.devices.config;

import com.vinu.devices.entity.DeviceState;
import java.util.Arrays;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

/** Lets query parameters use the same state names as the JSON bodies, for example {@code ?state=in-use}. */
@Component
class DeviceStateConverter implements Converter<String, DeviceState> {

    @Override
    public DeviceState convert(String value) {
        return Arrays.stream(DeviceState.values())
                .filter(state -> state.getValue().equals(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown device state: " + value));
    }
}
