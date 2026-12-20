package com.vinu.devices.entity;

import com.vinu.devices.exception.DeviceInUseException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/** A device and the rules for changing it. There are no setters, so changes have to go through {@link #update}. */
@Entity
@Table(name = "devices")
public class Device {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String brand;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeviceState state;

    @Column(nullable = false, updatable = false)
    private Instant creationTime;

    /** Increased by Hibernate on every update, so that saving or deleting an outdated copy fails. */
    @Version
    private long version;

    /** Required by JPA. */
    protected Device() {
    }

    /** Creates a device whose creation time is set when it is first saved. */
    public Device(String name, String brand, DeviceState state) {
        this(name, brand, state, null);
    }

    public Device(String name, String brand, DeviceState state, Instant creationTime) {
        this.name = name;
        this.brand = brand;
        this.state = state;
        this.creationTime = creationTime;
    }

    @PrePersist
    void setCreationTime() {
        if (creationTime == null) {
            // PostgreSQL stores microseconds, so truncate to return the same value now and on later reads
            creationTime = Instant.now().truncatedTo(ChronoUnit.MICROS);
        }
    }

    /**
     * Changes the device. The name and brand are locked while it is in use, even if the same update releases it:
     * it has to be released first.
     */
    public void update(String name, String brand, DeviceState state) {
        boolean renamed = !this.name.equals(name) || !this.brand.equals(brand);
        if (isInUse() && renamed) {
            throw new DeviceInUseException("Name and brand cannot be changed while the device is in use");
        }
        this.name = name;
        this.brand = brand;
        this.state = state;
    }

    public void checkCanBeDeleted() {
        if (isInUse()) {
            throw new DeviceInUseException("A device cannot be deleted while it is in use");
        }
    }

    private boolean isInUse() {
        return state == DeviceState.IN_USE;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getBrand() {
        return brand;
    }

    public DeviceState getState() {
        return state;
    }

    public Instant getCreationTime() {
        return creationTime;
    }
}
