package com.vinu.devices.repository;

import com.vinu.devices.entity.Device;
import com.vinu.devices.entity.DeviceState;
import org.springframework.data.jpa.domain.Specification;

/** Optional filters for device listings. A null value means "do not filter". */
public final class DeviceSpecifications {

    private DeviceSpecifications() {
    }

    public static Specification<Device> hasBrand(String brand) {
        return (device, query, builder) -> brand == null ? null : builder.equal(device.get("brand"), brand);
    }

    public static Specification<Device> hasState(DeviceState state) {
        return (device, query, builder) -> state == null ? null : builder.equal(device.get("state"), state);
    }
}
