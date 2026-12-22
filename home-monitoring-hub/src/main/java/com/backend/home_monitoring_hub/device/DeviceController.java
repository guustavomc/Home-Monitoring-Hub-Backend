package com.backend.home_monitoring_hub.device;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/devices")
public class DeviceController {

    private final DeviceService service;

    public DeviceController(DeviceService service) {
        this.service = service;
    }

    @GetMapping
    public List<DeviceSummaryResponse> getDevices() {
        return service.getDevices();
    }

    @GetMapping("/{deviceId}")
    public ResponseEntity<DeviceSummaryResponse> getDevice(@PathVariable String deviceId) {
        return service.getDevice(deviceId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{deviceId}/status")
    public List<DeviceStatusEventResponse> getStatusHistory(
            @PathVariable String deviceId,
            @RequestParam(defaultValue = "" + DeviceService.DEFAULT_LIMIT) int limit) {
        return service.getStatusHistory(deviceId, limit);
    }
}
