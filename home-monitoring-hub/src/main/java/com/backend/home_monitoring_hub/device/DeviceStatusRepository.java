package com.backend.home_monitoring_hub.device;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DeviceStatusRepository extends JpaRepository<DeviceStatusEvent, Long> {

    Optional<DeviceStatusEvent> findTopByDeviceIdOrderByTimestampDescIdDesc(String deviceId);

    List<DeviceStatusEvent> findByDeviceIdOrderByTimestampDescIdDesc(String deviceId, Limit limit);

    @Query(value = """
            SELECT DISTINCT ON (device_id) *
            FROM device_status_events
            ORDER BY device_id, timestamp DESC, id DESC
            """, nativeQuery = true)
    List<DeviceStatusEvent> findLatestPerDevice();
}
