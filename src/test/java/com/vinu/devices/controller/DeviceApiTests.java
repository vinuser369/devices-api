package com.vinu.devices.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

    @Test
    void listsAllDevicesOldestFirst() throws Exception {
        saveDevice("Newest", "Apple", DeviceState.AVAILABLE, CREATED.plusSeconds(60));
        saveDevice("Oldest", "Google", DeviceState.IN_USE, CREATED);

        mockMvc.perform(get(DEVICES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Oldest", "Newest")))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    void ignoresASortParameter() throws Exception {
        saveDevice("Oldest", "Google", DeviceState.AVAILABLE, CREATED);
        saveDevice("Newest", "Apple", DeviceState.AVAILABLE, CREATED.plusSeconds(60));

        mockMvc.perform(get(DEVICES).param("sort", "unknown,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Oldest", "Newest")));
    }

    @Test
    void returnsTheRequestedPage() throws Exception {
        saveDevice("First", "Apple", DeviceState.AVAILABLE, CREATED);
        saveDevice("Second", "Apple", DeviceState.AVAILABLE, CREATED.plusSeconds(1));
        saveDevice("Third", "Apple", DeviceState.AVAILABLE, CREATED.plusSeconds(2));

        mockMvc.perform(get(DEVICES).param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Third")))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.totalPages").value(2));
    }

    @Test
    void limitsThePageSize() throws Exception {
        mockMvc.perform(get(DEVICES).param("size", "5000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(100));
    }

    @Test
    void filtersByBrand() throws Exception {
        saveDevice("iPhone", "Apple", DeviceState.AVAILABLE);
        saveDevice("Pixel", "Google", DeviceState.AVAILABLE);

        mockMvc.perform(get(DEVICES).param("brand", "Google"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Pixel")));
    }

    @Test
    void filtersByState() throws Exception {
        saveDevice("iPhone", "Apple", DeviceState.AVAILABLE);
        saveDevice("Pixel", "Google", DeviceState.IN_USE);

        mockMvc.perform(get(DEVICES).param("state", "in-use"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Pixel")));
    }

    @Test
    void filtersByBrandAndStateTogether() throws Exception {
        saveDevice("iPhone", "Apple", DeviceState.IN_USE);
        saveDevice("iPad", "Apple", DeviceState.AVAILABLE);
        saveDevice("Pixel", "Google", DeviceState.IN_USE);

        mockMvc.perform(get(DEVICES).param("brand", "Apple").param("state", "in-use"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("iPhone")));
    }

    @Test
    void returnsAnEmptyPageWhenNothingMatches() throws Exception {
        saveDevice("iPhone", "Apple", DeviceState.AVAILABLE);

        mockMvc.perform(get(DEVICES).param("brand", "Nokia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", empty()));
    }

    @Test
    void rejectsAnUnknownStateFilter() throws Exception {
        mockMvc.perform(get(DEVICES).param("state", "broken"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void replacesAllFieldsOnFullUpdate() throws Exception {
        Device device = saveDevice("Pixel 9", "Google", DeviceState.AVAILABLE);

        mockMvc.perform(put(DEVICES + "/{id}", device.getId()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Galaxy S26", "brand": "Samsung", "state": "inactive"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Galaxy S26"));

        Device saved = repository.findById(device.getId()).orElseThrow();
        assertThat(saved.getName()).isEqualTo("Galaxy S26");
        assertThat(saved.getBrand()).isEqualTo("Samsung");
        assertThat(saved.getState()).isEqualTo(DeviceState.INACTIVE);
        assertThat(saved.getCreationTime()).isEqualTo(CREATED);
    }

    @Test
    void changesOnlyTheGivenFieldsOnPartialUpdate() throws Exception {
        Device device = saveDevice("Pixel 9", "Google", DeviceState.AVAILABLE);

        mockMvc.perform(patch(DEVICES + "/{id}", device.getId()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"state": "in-use"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("in-use"));

        Device saved = repository.findById(device.getId()).orElseThrow();
        assertThat(saved.getName()).isEqualTo("Pixel 9");
        assertThat(saved.getBrand()).isEqualTo("Google");
        assertThat(saved.getState()).isEqualTo(DeviceState.IN_USE);
    }

    @Test
    void returnsNotFoundWhenUpdatingAnUnknownDevice() throws Exception {
        String body = """
                {"name": "Pixel 10", "brand": "Google", "state": "available"}
                """;

        mockMvc.perform(put(DEVICES + "/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch(DEVICES + "/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletesOnlyTheGivenDevice() throws Exception {
        Device device = saveDevice("Pixel 10", "Google", DeviceState.AVAILABLE);
        Device other = saveDevice("iPhone", "Apple", DeviceState.AVAILABLE);

        mockMvc.perform(delete(DEVICES + "/{id}", device.getId()))
                .andExpect(status().isNoContent());

        assertThat(repository.existsById(device.getId())).isFalse();
        assertThat(repository.existsById(other.getId())).isTrue();
    }

    @Test
    void returnsNotFoundWhenDeletingAnUnknownDevice() throws Exception {
        mockMvc.perform(delete(DEVICES + "/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    private Device saveDevice(String name, String brand, DeviceState state) {
        return saveDevice(name, brand, state, CREATED);
    }

    private Device saveDevice(String name, String brand, DeviceState state, Instant creationTime) {
        return repository.saveAndFlush(new Device(name, brand, state, creationTime));
    }
}
