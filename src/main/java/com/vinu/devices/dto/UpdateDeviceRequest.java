package com.vinu.devices.dto;

import com.vinu.devices.entity.DeviceState;

/** A full update: every field replaces the current value. */
public record UpdateDeviceRequest(String name, String brand, DeviceState state) {
}
