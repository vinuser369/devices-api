package com.vinu.devices.dto;

import com.vinu.devices.entity.DeviceState;

/** If {@code state} is missing, the device is created as available. */
public record CreateDeviceRequest(String name, String brand, DeviceState state) {
}
