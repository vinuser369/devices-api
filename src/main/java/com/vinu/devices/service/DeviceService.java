package com.vinu.devices.service;

import com.vinu.devices.dto.CreateDeviceRequest;
import com.vinu.devices.dto.DeviceResponse;
import com.vinu.devices.dto.PatchDeviceRequest;
import com.vinu.devices.dto.UpdateDeviceRequest;
import com.vinu.devices.entity.Device;
import com.vinu.devices.entity.DeviceState;
import com.vinu.devices.exception.DeviceNotFoundException;
import com.vinu.devices.repository.DeviceRepository;
import com.vinu.devices.repository.DeviceSpecifications;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Handles each request in one transaction. The rules for devices in use are in {@code Device}. */
@Service
@Transactional(readOnly = true)
public class DeviceService {

    private final DeviceRepository repository;

    public DeviceService(DeviceRepository repository) {
        this.repository = repository;
    }

    /** Saves a new device, which is available unless the request says otherwise. */
    @Transactional
    public DeviceResponse create(CreateDeviceRequest request) {
        DeviceState state = request.state() == null ? DeviceState.AVAILABLE : request.state();
        Device device = repository.save(new Device(request.name(), request.brand(), state));
        return DeviceResponse.from(device);
    }

    /** Returns one device, or fails if it does not exist. */
    public DeviceResponse get(UUID id) {
        return DeviceResponse.from(findDevice(id));
    }

    /** Lists devices, optionally filtered by brand, state or both. */
    public Page<DeviceResponse> list(String brand, DeviceState state, Pageable pageable) {
        Specification<Device> filter = DeviceSpecifications.hasBrand(brand).and(DeviceSpecifications.hasState(state));
        return repository.findAll(filter, pageable).map(DeviceResponse::from);
    }

    /** Replaces the name, brand and state. */
    @Transactional
    public DeviceResponse update(UUID id, UpdateDeviceRequest request) {
        Device device = findDevice(id);
        device.update(request.name(), request.brand(), request.state());
        return DeviceResponse.from(repository.save(device));
    }

    /** Replaces only the values that were sent. A null value means "not sent". */
    @Transactional
    public DeviceResponse patch(UUID id, PatchDeviceRequest request) {
        Device device = findDevice(id);
        device.update(
                request.name() == null ? device.getName() : request.name(),
                request.brand() == null ? device.getBrand() : request.brand(),
                request.state() == null ? device.getState() : request.state());
        return DeviceResponse.from(repository.save(device));
    }

    /** Deletes a device, unless it is in use. */
    @Transactional
    public void delete(UUID id) {
        Device device = findDevice(id);
        device.checkCanBeDeleted();
        repository.delete(device);
    }

    /** Every method finds its device here, so an unknown ID always gives the same error. */
    private Device findDevice(UUID id) {
        return repository.findById(id).orElseThrow(() -> new DeviceNotFoundException(id));
    }
}
