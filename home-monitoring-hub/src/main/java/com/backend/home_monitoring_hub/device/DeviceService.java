package com.backend.home_monitoring_hub.device;

import com.backend.home_monitoring_hub.reading.Reading;
import com.backend.home_monitoring_hub.reading.ReadingRepository;
import com.backend.home_monitoring_hub.reading.ReadingResponse;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DeviceService {

    public static final int DEFAULT_LIMIT = 50;
    public static final int MAX_LIMIT = 1000;

    private final DeviceStatusRepository statusRepository;
    private final ReadingRepository readingRepository;

    public DeviceService(DeviceStatusRepository statusRepository, ReadingRepository readingRepository) {
        this.statusRepository = statusRepository;
        this.readingRepository = readingRepository;
    }

    @Transactional
    public boolean recordStatus(String deviceId, DeviceStatus status, Instant timestamp) {
        Optional<DeviceStatusEvent> latest = statusRepository.findTopByDeviceIdOrderByTimestampDescIdDesc(deviceId);
        if (latest.isPresent() && latest.get().getStatus() == status) {
            return false;
        }

        DeviceStatusEvent event = new DeviceStatusEvent();
        event.setDeviceId(deviceId);
        event.setStatus(status);
        event.setTimestamp(timestamp);
        statusRepository.save(event);
        return true;
    }

    public List<DeviceSummaryResponse> getDevices() {
        Map<String, DeviceStatusEvent> latestStatuses = statusRepository.findLatestPerDevice().stream()
                .collect(Collectors.toMap(DeviceStatusEvent::getDeviceId, Function.identity()));
        Map<String, Reading> latestReadings = readingRepository.findLatestPerDevice().stream()
                .collect(Collectors.toMap(Reading::getDeviceId, Function.identity()));

        Set<String> deviceIds = new TreeSet<>();
        deviceIds.addAll(latestStatuses.keySet());
        deviceIds.addAll(latestReadings.keySet());

        return deviceIds.stream()
                .map(id -> toSummary(id, latestStatuses.get(id), latestReadings.get(id)))
                .toList();
    }

    public Optional<DeviceSummaryResponse> getDevice(String deviceId) {
        DeviceStatusEvent latestStatus = statusRepository.findTopByDeviceIdOrderByTimestampDescIdDesc(deviceId)
                .orElse(null);
        Reading latestReading = readingRepository.findTopByDeviceIdOrderByTimestampDesc(deviceId)
                .orElse(null);

        if (latestStatus == null && latestReading == null) {
            return Optional.empty();
        }
        return Optional.of(toSummary(deviceId, latestStatus, latestReading));
    }

    public List<DeviceStatusEventResponse> getStatusHistory(String deviceId, int limit) {
        if (limit < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be at least 1");
        }
        Limit cappedLimit = Limit.of(Math.min(limit, MAX_LIMIT));
        return statusRepository.findByDeviceIdOrderByTimestampDescIdDesc(deviceId, cappedLimit).stream()
                .map(DeviceStatusEventResponse::from)
                .toList();
    }

    private static DeviceSummaryResponse toSummary(String deviceId, DeviceStatusEvent latestStatus, Reading latestReading) {
        String status = latestStatus != null ? latestStatus.getStatus().getValue() : DeviceSummaryResponse.UNKNOWN_STATUS;
        Instant statusChangedAt = latestStatus != null ? latestStatus.getTimestamp() : null;
        ReadingResponse reading = latestReading != null ? ReadingResponse.from(latestReading) : null;
        return new DeviceSummaryResponse(deviceId, status, statusChangedAt, reading);
    }
}
