package com.vinu.devices.exception;

/** Thrown when a change is not allowed because the device is in use. Clients get a 409. */
public class DeviceInUseException extends RuntimeException {

    public DeviceInUseException(String message) {
        super(message);
    }
}
