package com.vinu.devices.dto;

import com.vinu.devices.entity.DeviceState;

/** A partial update: fields that are missing or null keep their current value. */
public record PatchDeviceRequest(String name, String brand, DeviceState state) {
}
