package com.vinu.devices.controller;

import com.vinu.devices.dto.CreateDeviceRequest;
import com.vinu.devices.dto.DeviceResponse;
import com.vinu.devices.dto.PatchDeviceRequest;
import com.vinu.devices.dto.UpdateDeviceRequest;
import com.vinu.devices.entity.DeviceState;
import com.vinu.devices.service.DeviceService;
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
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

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

    @PostMapping
    public ResponseEntity<DeviceResponse> create(@Valid @RequestBody CreateDeviceRequest request) {
        DeviceResponse device = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(device.id())
                .toUri();
        return ResponseEntity.created(location).body(device);
    }

    @GetMapping("/{id}")
    public DeviceResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @GetMapping
    public PagedModel<DeviceResponse> list(
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) DeviceState state,
            @PageableDefault(size = DEFAULT_PAGE_SIZE) Pageable pageable) {
        Pageable page = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), LIST_ORDER);
        return new PagedModel<>(service.list(brand, state, page));
    }

    @PutMapping("/{id}")
    public DeviceResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateDeviceRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}")
    public DeviceResponse patch(@PathVariable UUID id, @Valid @RequestBody PatchDeviceRequest request) {
        return service.patch(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
