package com.vinu.devices.controller;

import com.vinu.devices.dto.CreateDeviceRequest;
import com.vinu.devices.dto.DeviceResponse;
import com.vinu.devices.dto.PatchDeviceRequest;
import com.vinu.devices.dto.TextRules;
import com.vinu.devices.dto.UpdateDeviceRequest;
import com.vinu.devices.entity.DeviceState;
import com.vinu.devices.service.DeviceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.net.URI;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** The REST API for devices. The rules for devices in use are in {@code Device}. */
@Tag(name = "Devices")
@RestController
@RequestMapping("/api/v1/devices")
public class DeviceController {

    /** Changes are logged here because the service's transaction has finished by then, so they are really saved. */
    private static final Logger log = LoggerFactory.getLogger(DeviceController.class);

    private static final String DEFAULT_PAGE_SIZE = "20";
    private static final int MAX_PAGE_SIZE = 100;

    /** Oldest first. The ID breaks ties, so the order is always the same. */
    private static final Sort LIST_ORDER = Sort.by("creationTime", "id");

    private final DeviceService service;

    public DeviceController(DeviceService service) {
        this.service = service;
    }

    /** Creates a device and returns its address in the {@code Location} header. */
    @Operation(summary = "Create a device", description = "The state defaults to available.")
    @ApiResponse(responseCode = "201", description = "Device created", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @PostMapping
    public ResponseEntity<DeviceResponse> create(@Valid @RequestBody CreateDeviceRequest request) {
        DeviceResponse device = service.create(request);
        log.info("Created device {} with state {}", device.id(), device.state());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(device.id())
                .toUri();
        return ResponseEntity.created(location).body(device);
    }

    /** Returns one device, or 404 if it does not exist. */
    @Operation(summary = "Fetch a device")
    @ApiResponse(responseCode = "200", description = "Device found", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "The ID is not a UUID")
    @ApiResponse(responseCode = "404", description = "Device not found")
    @GetMapping("/{id}")
    public DeviceResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    /** Returns one page of devices. The brand and state filters are optional and can be combined. */
    @Operation(
            summary = "List devices",
            description = "Oldest first. The brand must be the full name, but upper and lower case are ignored.")
    @ApiResponse(responseCode = "200", description = "One page of devices", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid filter, page number or page size")
    @GetMapping
    public PagedModel<DeviceResponse> list(
            @RequestParam(required = false)
            @Pattern(regexp = TextRules.STORABLE_TEXT, message = TextRules.STORABLE_TEXT_MESSAGE) String brand,
            @RequestParam(required = false) DeviceState state,
            @Parameter(description = "Page number, starting at 0")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Devices per page. Values above 100 are reduced to 100.")
            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE) @Min(1) int size) {
        int pageSize = Math.min(size, MAX_PAGE_SIZE);
        // JPA takes the number of rows to skip as an int, so a larger value would fail with a 500
        if ((long) page * pageSize > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The page number is too large");
        }
        return new PagedModel<>(service.list(brand, state, PageRequest.of(page, pageSize, LIST_ORDER)));
    }

    /** Replaces all values. The name and brand must stay the same while the device is in use. */
    @Operation(summary = "Update a device", description = "Replaces the name, brand and state.")
    @ApiResponse(responseCode = "200", description = "Device updated", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Device not found")
    @ApiResponse(
            responseCode = "409",
            description = "The name or brand is locked because the device is in use, or another request changed it")
    @PutMapping("/{id}")
    public DeviceResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateDeviceRequest request) {
        DeviceResponse device = service.update(id, request);
        log.info("Updated device {} with state {}", id, device.state());
        return device;
    }

    /** Changes only the values that are sent. The same in-use rule applies as for a full update. */
    @Operation(summary = "Partially update a device", description = "Changes only the fields that are sent.")
    @ApiResponse(responseCode = "200", description = "Device updated", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Device not found")
    @ApiResponse(
            responseCode = "409",
            description = "The name or brand is locked because the device is in use, or another request changed it")
    @PatchMapping("/{id}")
    public DeviceResponse patch(@PathVariable UUID id, @Valid @RequestBody PatchDeviceRequest request) {
        DeviceResponse device = service.patch(id, request);
        log.info("Updated device {} with state {}", id, device.state());
        return device;
    }

    /** Deletes a device, unless it is in use. */
    @Operation(summary = "Delete a device")
    @ApiResponse(responseCode = "204", description = "Device deleted")
    @ApiResponse(responseCode = "400", description = "The ID is not a UUID")
    @ApiResponse(responseCode = "404", description = "Device not found")
    @ApiResponse(responseCode = "409", description = "The device is in use, or another request changed it")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
        log.info("Deleted device {}", id);
    }
}
