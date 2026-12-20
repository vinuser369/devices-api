package com.vinu.devices.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vinu.devices.dto.CreateDeviceRequest;
import com.vinu.devices.dto.DeviceResponse;
import com.vinu.devices.dto.PatchDeviceRequest;
import com.vinu.devices.entity.Device;
import com.vinu.devices.entity.DeviceState;
import com.vinu.devices.exception.DeviceInUseException;
import com.vinu.devices.exception.DeviceNotFoundException;
import com.vinu.devices.repository.DeviceRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Checks the service on its own, with a mocked repository. */
@ExtendWith(MockitoExtension.class)
class DeviceServiceTests {

    private static final UUID ID = UUID.randomUUID();

    @Mock
    private DeviceRepository repository;

    @InjectMocks
    private DeviceService service;

    /** The request contains no state. */
    @Test
    void createsDevicesAsAvailableByDefault() {
        when(repository.save(any(Device.class))).thenAnswer(call -> call.getArgument(0));

        DeviceResponse created = service.create(new CreateDeviceRequest("Pixel 9", "Google", null, null));

        assertThat(created.state()).isEqualTo(DeviceState.AVAILABLE);
    }

    /** Only the name is sent, so the brand and state must stay the same. */
    @Test
    void keepsValuesThatAreNotSentInAPartialUpdate() {
        Device device = new Device("Pixel 9", "Google", DeviceState.AVAILABLE);
        when(repository.findById(ID)).thenReturn(Optional.of(device));
        when(repository.save(device)).thenReturn(device);

        DeviceResponse updated = service.patch(ID, new PatchDeviceRequest("Pixel 10", null, null, null));

        assertThat(updated.name()).isEqualTo("Pixel 10");
        assertThat(updated.brand()).isEqualTo("Google");
        assertThat(updated.state()).isEqualTo(DeviceState.AVAILABLE);
    }

    /** The message contains the ID, so clients can see which device is missing. */
    @Test
    void failsWhenTheDeviceDoesNotExist() {
        when(repository.findById(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(ID))
                .isInstanceOf(DeviceNotFoundException.class)
                .hasMessageContaining(ID.toString());
    }

    /** The device is available, so it may be deleted. */
    @Test
    void deletesADeviceThatIsNotInUse() {
        Device device = new Device("Pixel 9", "Google", DeviceState.AVAILABLE);
        when(repository.findById(ID)).thenReturn(Optional.of(device));

        service.delete(ID);

        verify(repository).delete(device);
    }

    /** The repository must not be asked to delete it at all. */
    @Test
    void doesNotDeleteADeviceInUse() {
        Device device = new Device("Pixel 9", "Google", DeviceState.IN_USE);
        when(repository.findById(ID)).thenReturn(Optional.of(device));

        assertThatThrownBy(() -> service.delete(ID)).isInstanceOf(DeviceInUseException.class);

        verify(repository, never()).delete(any(Device.class));
    }
}
