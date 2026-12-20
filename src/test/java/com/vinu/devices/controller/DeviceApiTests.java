package com.vinu.devices.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vinu.devices.TestcontainersConfiguration;
import com.vinu.devices.entity.Device;
import com.vinu.devices.entity.DeviceState;
import com.vinu.devices.repository.DeviceRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Exercises the API through HTTP requests down to a real PostgreSQL database. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DeviceApiTests {

    private static final String DEVICES = "/api/v1/devices";
    private static final Instant CREATED = Instant.parse("2026-01-15T10:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DeviceRepository repository;

    @BeforeEach
    void clearDevices() {
        repository.deleteAllInBatch();
    }

    @Test
    void createsADevice() throws Exception {
        mockMvc.perform(post(DEVICES).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Pixel 10", "brand": "Google", "state": "in-use"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Pixel 10"))
                .andExpect(jsonPath("$.brand").value("Google"))
                .andExpect(jsonPath("$.state").value("in-use"))
                .andExpect(jsonPath("$.creationTime").isNotEmpty());

        Device saved = repository.findAll().getFirst();
        assertThat(saved.getName()).isEqualTo("Pixel 10");
        assertThat(saved.getState()).isEqualTo(DeviceState.IN_USE);
    }

    @Test
    void pointsToTheNewDeviceInTheLocationHeader() throws Exception {
        String location = mockMvc.perform(post(DEVICES).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Pixel 10", "brand": "Google"}
                        """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        UUID id = repository.findAll().getFirst().getId();
        assertThat(location).endsWith(DEVICES + "/" + id);
    }

    @Test
    void createsDevicesAsAvailableByDefault() throws Exception {
        mockMvc.perform(post(DEVICES).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Pixel 10", "brand": "Google"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.state").value("available"));
    }

    @Test
    void fetchesADevice() throws Exception {
        Device device = saveDevice("Pixel 10", "Google", DeviceState.INACTIVE);

        mockMvc.perform(get(DEVICES + "/{id}", device.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(device.getId().toString()))
                .andExpect(jsonPath("$.name").value("Pixel 10"))
                .andExpect(jsonPath("$.brand").value("Google"))
                .andExpect(jsonPath("$.state").value("inactive"))
                .andExpect(jsonPath("$.creationTime").value("2026-01-15T10:00:00Z"));
    }

    @Test
    void returnsNotFoundForAnUnknownDevice() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(get(DEVICES + "/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Device " + id + " was not found"));
    }

    private Device saveDevice(String name, String brand, DeviceState state) {
        return repository.saveAndFlush(new Device(name, brand, state, CREATED));
    }
}
