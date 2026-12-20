package com.vinu.devices.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.vinu.devices.TestcontainersConfiguration;
import com.vinu.devices.entity.Device;
import com.vinu.devices.entity.DeviceState;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

/** Checks that devices are stored correctly in a real PostgreSQL database. */
@DataJpaTest
@Import(TestcontainersConfiguration.class)
class DeviceRepositoryTests {

    private static final Instant CREATED = Instant.parse("2026-01-15T10:00:00Z");

    @Autowired
    private DeviceRepository repository;

    @Autowired
    private EntityManager entityManager;

    /** Clears the entity manager first, so the device really comes from the database. */
    @Test
    void savesAndReadsBackADevice() {
        Device saved = repository.saveAndFlush(new Device("Pixel 10", "Google", DeviceState.IN_USE, CREATED));
        entityManager.clear();

        Device found = repository.findById(saved.getId()).orElseThrow();

        assertThat(found.getName()).isEqualTo("Pixel 10");
        assertThat(found.getBrand()).isEqualTo("Google");
        assertThat(found.getState()).isEqualTo(DeviceState.IN_USE);
        assertThat(found.getCreationTime()).isEqualTo(CREATED);
    }

    /** The time must also be the same after reading it back, as PostgreSQL only stores microseconds. */
    @Test
    void setsTheCreationTimeWhenADeviceIsFirstSaved() {
        Instant before = Instant.now().truncatedTo(ChronoUnit.MICROS);

        Device saved = repository.saveAndFlush(new Device("Pixel 10", "Google", DeviceState.AVAILABLE));
        Instant creationTime = saved.getCreationTime();
        entityManager.clear();

        assertThat(creationTime).isBetween(before, Instant.now());
        assertThat(repository.findById(saved.getId()).orElseThrow().getCreationTime()).isEqualTo(creationTime);
    }
}
