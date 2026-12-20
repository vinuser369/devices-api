package com.vinu.devices.controller;

import com.vinu.devices.dto.CreateDeviceRequest;
import com.vinu.devices.dto.DeviceResponse;
import com.vinu.devices.dto.PatchDeviceRequest;
import com.vinu.devices.dto.UpdateDeviceRequest;
import com.vinu.devices.entity.DeviceState;
import com.vinu.devices.service.DeviceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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

@Tag(name = "Devices")
@RestController
@RequestMapping("/api/v1/devices")
public class DeviceController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    /** Oldest first. The ID breaks ties, so devices never repeat or go missing between pages. */
    private static final Sort LIST_ORDER = Sort.by("creationTime", "id");

    private final DeviceService service;

    public DeviceController(DeviceService service) {
        this.service = service;
    }

    @Operation(summary = "Create a device", description = "The state defaults to available.")
    @ApiResponse(responseCode = "201", description = "Device created", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @PostMapping
    public ResponseEntity<DeviceResponse> create(@Valid @RequestBody CreateDeviceRequest request) {
        DeviceResponse device = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(device.id())
                .toUri();
        return ResponseEntity.created(location).body(device);
    }

    @Operation(summary = "Fetch a device")
    @ApiResponse(responseCode = "200", description = "Device found", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "The ID is not a UUID")
    @ApiResponse(responseCode = "404", description = "Device not found")
    @GetMapping("/{id}")
    public DeviceResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @Operation(
            summary = "List devices",
            description = "Oldest first. The brand must match exactly, including upper and lower case.")
    @Parameter(name = "page", in = ParameterIn.QUERY, description = "Page number, starting at 0",
            schema = @Schema(type = "integer", defaultValue = "0", minimum = "0"))
    @Parameter(name = "size", in = ParameterIn.QUERY, description = "Devices per page",
            schema = @Schema(type = "integer", defaultValue = "" + DEFAULT_PAGE_SIZE, minimum = "1", maximum = "100"))
    @ApiResponse(responseCode = "200", description = "One page of devices", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid filter or page number")
    @GetMapping
    public PagedModel<DeviceResponse> list(
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) DeviceState state,
            @Parameter(hidden = true) @PageableDefault(size = DEFAULT_PAGE_SIZE) Pageable pageable) {
        if ((long) pageable.getPageNumber() * pageable.getPageSize() > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The page number is too large");
        }
        Pageable page = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), LIST_ORDER);
        return new PagedModel<>(service.list(brand, state, page));
    }

    @Operation(summary = "Update a device", description = "Replaces the name, brand and state.")
    @ApiResponse(responseCode = "200", description = "Device updated", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Device not found")
    @ApiResponse(
            responseCode = "409",
            description = "The name or brand is locked because the device is in use, or another request changed it")
    @PutMapping("/{id}")
    public DeviceResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateDeviceRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "Partially update a device", description = "Changes only the fields that are sent.")
    @ApiResponse(responseCode = "200", description = "Device updated", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Device not found")
    @ApiResponse(
            responseCode = "409",
            description = "The name or brand is locked because the device is in use, or another request changed it")
    @PatchMapping("/{id}")
    public DeviceResponse patch(@PathVariable UUID id, @Valid @RequestBody PatchDeviceRequest request) {
        return service.patch(id, request);
    }

    @Operation(summary = "Delete a device")
    @ApiResponse(responseCode = "204", description = "Device deleted")
    @ApiResponse(responseCode = "400", description = "The ID is not a UUID")
    @ApiResponse(responseCode = "404", description = "Device not found")
    @ApiResponse(responseCode = "409", description = "The device is in use, or another request changed it")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
