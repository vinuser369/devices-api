package com.vinu.devices.entity;

import com.fasterxml.jackson.annotation.JsonValue;

/** The states of a device. The API uses the lower-case values, and the database stores the constant names. */
public enum DeviceState {
    AVAILABLE("available"),
    IN_USE("in-use"),
    INACTIVE("inactive");

    private final String value;

    DeviceState(String value) {
        this.value = value;
    }

    /** The name used in the API, for example {@code in-use}. */
    @JsonValue
    public String getValue() {
        return value;
    }
}
