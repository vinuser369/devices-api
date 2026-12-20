package com.vinu.devices.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vinu.devices.TestcontainersConfiguration;
import com.vinu.devices.entity.Device;
import com.vinu.devices.entity.DeviceState;
import com.vinu.devices.repository.DeviceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Checks that the in-use rules apply to every endpoint that changes a device. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DeviceInUseTests {

    private static final String DEVICE = "/api/v1/devices/{id}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DeviceRepository repository;

    private Device device;

    @BeforeEach
    void saveADeviceInUse() {
        repository.deleteAllInBatch();
        device = repository.saveAndFlush(new Device("Pixel 9", "Google", DeviceState.IN_USE));
    }

    @Test
    void rejectsAFullUpdateThatRenamesTheDevice() throws Exception {
        mockMvc.perform(put(DEVICE, device.getId()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Pixel 10", "brand": "Google", "state": "available"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Name and brand cannot be changed while the device is in use"));

        assertDevice("Pixel 9", "Google", DeviceState.IN_USE);
    }

    @Test
    void rejectsAPartialUpdateThatChangesTheBrand() throws Exception {
        mockMvc.perform(patch(DEVICE, device.getId()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"brand": "Samsung"}
                        """))
                .andExpect(status().isConflict());

        assertDevice("Pixel 9", "Google", DeviceState.IN_USE);
    }

    @Test
    void allowsAFullUpdateThatOnlyChangesTheState() throws Exception {
        mockMvc.perform(put(DEVICE, device.getId()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Pixel 9", "brand": "Google", "state": "available"}
                        """))
                .andExpect(status().isOk());

        assertDevice("Pixel 9", "Google", DeviceState.AVAILABLE);
    }

    @Test
    void allowsAPartialUpdateThatOnlyChangesTheState() throws Exception {
        mockMvc.perform(patch(DEVICE, device.getId()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"state": "inactive"}
                        """))
                .andExpect(status().isOk());

        assertDevice("Pixel 9", "Google", DeviceState.INACTIVE);
    }

    @Test
    void rejectsDeletingTheDevice() throws Exception {
        mockMvc.perform(delete(DEVICE, device.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("A device cannot be deleted while it is in use"));

        assertThat(repository.existsById(device.getId())).isTrue();
    }

    private void assertDevice(String name, String brand, DeviceState state) {
        Device saved = repository.findById(device.getId()).orElseThrow();
        assertThat(saved.getName()).isEqualTo(name);
        assertThat(saved.getBrand()).isEqualTo(brand);
        assertThat(saved.getState()).isEqualTo(state);
    }
}
