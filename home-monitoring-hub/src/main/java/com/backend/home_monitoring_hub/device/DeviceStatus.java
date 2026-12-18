package com.backend.home_monitoring_hub.device;

import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;
import java.util.Optional;

public enum DeviceStatus {
    ONLINE("online"),
    OFFLINE("offline");

    private final String value;

    DeviceStatus(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    public static Optional<DeviceStatus> fromPayload(String payload) {
        if (payload == null) {
            return Optional.empty();
        }
        return switch (payload.trim().toLowerCase(Locale.ROOT)) {
            case "online" -> Optional.of(ONLINE);
            case "offline" -> Optional.of(OFFLINE);
            default -> Optional.empty();
        };
    }
}
