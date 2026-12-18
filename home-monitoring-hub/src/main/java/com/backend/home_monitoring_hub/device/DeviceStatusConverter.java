package com.backend.home_monitoring_hub.device;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class DeviceStatusConverter implements AttributeConverter<DeviceStatus, String> {

    @Override
    public String convertToDatabaseColumn(DeviceStatus status) {
        return status == null ? null : status.getValue();
    }

    @Override
    public DeviceStatus convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }
        return DeviceStatus.fromPayload(dbData)
                .orElseThrow(() -> new IllegalArgumentException("Unknown device status in database: " + dbData));
    }
}
