package com.vinu.devices.repository;

import com.vinu.devices.entity.Device;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Database access for devices. Spring Data creates the implementation; the specifications add optional filters. */
public interface DeviceRepository extends JpaRepository<Device, UUID>, JpaSpecificationExecutor<Device> {
}
