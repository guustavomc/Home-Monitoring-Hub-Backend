package com.backend.home_monitoring_hub.device;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "device_status_events",
       indexes = @Index(name = "idx_device_status_events_device_timestamp", columnList = "device_id, timestamp"))
public class DeviceStatusEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "device_id", nullable = false, length = 64)
    private String deviceId;

    @Column(nullable = false, length = 16)
    private DeviceStatus status;

    @Column(nullable = false)
    private Instant timestamp;

    public Long getId() {
        return id;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public DeviceStatus getStatus() {
        return status;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public void setStatus(DeviceStatus status) {
        this.status = status;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
