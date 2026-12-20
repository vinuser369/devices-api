package com.vinu.devices.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vinu.devices.exception.DeviceInUseException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** Checks the in-use rules without Spring or a database. */
class DeviceTests {

    /** A rejected update must not change anything, not even the state. */
    @ParameterizedTest
    @CsvSource({
            "Pixel 10, Google, IN_USE",
            "Pixel 9, Samsung, IN_USE",
            // Releasing the device in the same update does not unlock it
            "Pixel 10, Google, AVAILABLE"})
    void locksNameAndBrandWhileInUse(String name, String brand, DeviceState state) {
        Device device = device(DeviceState.IN_USE);

        assertThatThrownBy(() -> device.update(name, brand, state)).isInstanceOf(DeviceInUseException.class);

        assertThat(device.getName()).isEqualTo("Pixel 9");
        assertThat(device.getBrand()).isEqualTo("Google");
        assertThat(device.getState()).isEqualTo(DeviceState.IN_USE);
    }

    /** Sending the current name and brand is allowed, because they do not change. */
    @Test
    void canBeReleasedWhileInUse() {
        Device device = device(DeviceState.IN_USE);

        device.update("Pixel 9", "Google", DeviceState.AVAILABLE);

        assertThat(device.getState()).isEqualTo(DeviceState.AVAILABLE);
    }

    /** Only devices in use are locked, so this covers all the other states. */
    @ParameterizedTest
    @EnumSource(value = DeviceState.class, names = "IN_USE", mode = EnumSource.Mode.EXCLUDE)
    void canBeRenamedAndDeletedWhenNotInUse(DeviceState state) {
        Device device = device(state);

        device.update("Galaxy S26", "Samsung", DeviceState.IN_USE);

        assertThat(device.getName()).isEqualTo("Galaxy S26");
        assertThat(device.getBrand()).isEqualTo("Samsung");
        assertThatCode(device(state)::checkCanBeDeleted).doesNotThrowAnyException();
    }

    /** A device has to be released before it can be deleted. */
    @Test
    void cannotBeDeletedWhileInUse() {
        assertThatThrownBy(device(DeviceState.IN_USE)::checkCanBeDeleted).isInstanceOf(DeviceInUseException.class);
    }

    private static Device device(DeviceState state) {
        return new Device("Pixel 9", "Google", state);
    }
}
