package com.backend.home_monitoring_hub.device;

import java.time.Instant;

public record DeviceStatusEventResponse(
        Long id,
        String deviceId,
        DeviceStatus status,
        Instant timestamp
) {
    public static DeviceStatusEventResponse from(DeviceStatusEvent event) {
        return new DeviceStatusEventResponse(
                event.getId(),
                event.getDeviceId(),
                event.getStatus(),
                event.getTimestamp()
        );
    }
}
