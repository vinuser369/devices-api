package com.vinu.devices.service;

import com.vinu.devices.dto.CreateDeviceRequest;
import com.vinu.devices.dto.DeviceResponse;
import com.vinu.devices.entity.Device;
import com.vinu.devices.entity.DeviceState;
import com.vinu.devices.exception.DeviceNotFoundException;
import com.vinu.devices.repository.DeviceRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DeviceService {

    private final DeviceRepository repository;

    public DeviceService(DeviceRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public DeviceResponse create(CreateDeviceRequest request) {
        DeviceState state = request.state() == null ? DeviceState.AVAILABLE : request.state();
        Device device = repository.save(new Device(request.name(), request.brand(), state));
        return DeviceResponse.from(device);
    }

    public DeviceResponse get(UUID id) {
        return DeviceResponse.from(findDevice(id));
    }

    private Device findDevice(UUID id) {
        return repository.findById(id).orElseThrow(() -> new DeviceNotFoundException(id));
    }
}
