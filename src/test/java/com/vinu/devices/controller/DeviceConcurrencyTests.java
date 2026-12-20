package com.vinu.devices.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vinu.devices.TestcontainersConfiguration;
import com.vinu.devices.entity.Device;
import com.vinu.devices.entity.DeviceState;
import com.vinu.devices.repository.DeviceRepository;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** Checks requests that overlap: another request always changes the device right after this one has read it. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DeviceConcurrencyTests {

    private static final String DEVICE = "/api/v1/devices/{id}";
    private static final String PUT_IN_USE = "UPDATE devices SET state = 'IN_USE', version = version + 1 WHERE id = ?";
    private static final String DELETE = "DELETE FROM devices WHERE id = ?";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoSpyBean
    private DeviceRepository repository;

    private UUID id;

    /** Every test starts with one available device. */
    @BeforeEach
    void saveAnAvailableDevice() {
        repository.deleteAllInBatch();
        id = repository.saveAndFlush(new Device("Pixel 9", "Google", DeviceState.AVAILABLE)).getId();
    }

    /** The device was still available when the request read it, so only the version shows the change. */
    @Test
    void doesNotDeleteADeviceThatWasJustPutInUse() throws Exception {
        afterTheDeviceIsRead(PUT_IN_USE);

        mockMvc.perform(delete(DEVICE, id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("The device was changed by another request. Fetch it again and retry."));

        assertThat(column("state")).isEqualTo("IN_USE");
    }

    /** The other change must also survive, so the device has to stay in use. */
    @Test
    void doesNotRenameADeviceThatWasJustPutInUse() throws Exception {
        afterTheDeviceIsRead(PUT_IN_USE);

        mockMvc.perform(patch(DEVICE, id).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Pixel 10"}
                        """))
                .andExpect(status().isConflict());

        assertThat(column("name")).isEqualTo("Pixel 9");
        assertThat(column("state")).isEqualTo("IN_USE");
    }

    /** This must be a 409, not a general 500. */
    @Test
    void reportsAConflictWhenTheDeviceWasJustDeleted() throws Exception {
        afterTheDeviceIsRead(DELETE);

        mockMvc.perform(patch(DEVICE, id).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Pixel 10"}
                        """))
                .andExpect(status().isConflict());
    }

    /** Runs the SQL in its own transaction, as a separate request would. */
    private void afterTheDeviceIsRead(String sql) {
        TransactionTemplate otherRequest = new TransactionTemplate(transactionManager);
        otherRequest.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        doAnswer(call -> {
            Optional<Device> device = Optional.ofNullable(entityManager.find(Device.class, id));
            otherRequest.executeWithoutResult(status -> jdbcTemplate.update(sql, id));
            return device;
        }).when(repository).findById(id);
    }

    private String column(String name) {
        return jdbcTemplate.queryForObject("SELECT " + name + " FROM devices WHERE id = ?", String.class, id);
    }
}
