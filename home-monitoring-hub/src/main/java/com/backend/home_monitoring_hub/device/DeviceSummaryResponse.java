package com.backend.home_monitoring_hub.device;

import com.backend.home_monitoring_hub.reading.ReadingResponse;

import java.time.Instant;

public record DeviceSummaryResponse(
        String deviceId,
        String status,
        Instant statusChangedAt,
        ReadingResponse latestReading
) {
    public static final String UNKNOWN_STATUS = "unknown";
}
