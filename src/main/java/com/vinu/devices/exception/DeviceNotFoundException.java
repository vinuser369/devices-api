package com.vinu.devices.exception;

import java.util.UUID;

/** Thrown when no device has the requested ID. Clients get a 404. */
public class DeviceNotFoundException extends RuntimeException {

    public DeviceNotFoundException(UUID id) {
        super("Device " + id + " was not found");
    }
}
