package com.backend.home_monitoring_hub.device;

import com.backend.home_monitoring_hub.reading.Reading;
import com.backend.home_monitoring_hub.reading.ReadingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeviceServiceTest {

    @Mock
    private DeviceStatusRepository statusRepository;

    @Mock
    private ReadingRepository readingRepository;

    @InjectMocks
    private DeviceService service;

    @Test
    void recordsFirstStatusEvent() {
        Instant now = Instant.parse("2026-12-18T12:00:00Z");
        when(statusRepository.findTopByDeviceIdOrderByTimestampDescIdDesc("livingroom"))
                .thenReturn(Optional.empty());

        boolean recorded = service.recordStatus("livingroom", DeviceStatus.ONLINE, now);

        assertThat(recorded).isTrue();
        ArgumentCaptor<DeviceStatusEvent> captor = ArgumentCaptor.forClass(DeviceStatusEvent.class);
        verify(statusRepository).save(captor.capture());
        assertThat(captor.getValue().getDeviceId()).isEqualTo("livingroom");
        assertThat(captor.getValue().getStatus()).isEqualTo(DeviceStatus.ONLINE);
        assertThat(captor.getValue().getTimestamp()).isEqualTo(now);
    }

    @Test
    void skipsDuplicateStatusEvent() {
        DeviceStatusEvent existing = statusEvent(1L, "livingroom", DeviceStatus.ONLINE, "2026-12-18T11:00:00Z");
        when(statusRepository.findTopByDeviceIdOrderByTimestampDescIdDesc("livingroom"))
                .thenReturn(Optional.of(existing));

        boolean recorded = service.recordStatus(
                "livingroom", DeviceStatus.ONLINE, Instant.parse("2026-12-18T12:00:00Z"));

        assertThat(recorded).isFalse();
        verify(statusRepository, never()).save(any());
    }

    @Test
    void recordsTransitionWhenStatusChanges() {
        DeviceStatusEvent existing = statusEvent(1L, "livingroom", DeviceStatus.ONLINE, "2026-12-18T11:00:00Z");
        Instant now = Instant.parse("2026-12-18T12:00:00Z");
        when(statusRepository.findTopByDeviceIdOrderByTimestampDescIdDesc("livingroom"))
                .thenReturn(Optional.of(existing));

        boolean recorded = service.recordStatus("livingroom", DeviceStatus.OFFLINE, now);

        assertThat(recorded).isTrue();
        verify(statusRepository).save(any(DeviceStatusEvent.class));
    }

    @Test
    void mergesDevicesFromStatusAndReadingsSortedById() {
        DeviceStatusEvent bedroomStatus = statusEvent(1L, "bedroom", DeviceStatus.OFFLINE, "2026-12-18T10:00:00Z");
        DeviceStatusEvent livingStatus = statusEvent(2L, "livingroom", DeviceStatus.ONLINE, "2026-12-18T11:00:00Z");
        Reading garageReading = reading(10L, "garage", "2026-12-18T11:05:00Z", 18.0);
        Reading livingReading = reading(11L, "livingroom", "2026-12-18T11:10:00Z", 24.5);

        when(statusRepository.findLatestPerDevice()).thenReturn(List.of(livingStatus, bedroomStatus));
        when(readingRepository.findLatestPerDevice()).thenReturn(List.of(livingReading, garageReading));

        List<DeviceSummaryResponse> devices = service.getDevices();

        assertThat(devices).extracting(DeviceSummaryResponse::deviceId)
                .containsExactly("bedroom", "garage", "livingroom");

        assertThat(devices.get(0).status()).isEqualTo("offline");
        assertThat(devices.get(0).latestReading()).isNull();

        assertThat(devices.get(1).status()).isEqualTo(DeviceSummaryResponse.UNKNOWN_STATUS);
        assertThat(devices.get(1).statusChangedAt()).isNull();
        assertThat(devices.get(1).latestReading().temperature()).isEqualTo(18.0);

        assertThat(devices.get(2).status()).isEqualTo("online");
        assertThat(devices.get(2).statusChangedAt()).isEqualTo(Instant.parse("2026-12-18T11:00:00Z"));
        assertThat(devices.get(2).latestReading().temperature()).isEqualTo(24.5);
    }

    @Test
    void returnsEmptyWhenDeviceHasNeverBeenSeen() {
        when(statusRepository.findTopByDeviceIdOrderByTimestampDescIdDesc("missing")).thenReturn(Optional.empty());
        when(readingRepository.findTopByDeviceIdOrderByTimestampDesc("missing")).thenReturn(Optional.empty());

        assertThat(service.getDevice("missing")).isEmpty();
    }

    @Test
    void capsStatusHistoryLimitAtMaximum() {
        when(statusRepository.findByDeviceIdOrderByTimestampDescIdDesc(any(), any())).thenReturn(List.of());

        service.getStatusHistory("livingroom", 5000);

        verify(statusRepository).findByDeviceIdOrderByTimestampDescIdDesc(
                "livingroom", Limit.of(DeviceService.MAX_LIMIT));
    }

    @Test
    void rejectsStatusHistoryLimitBelowOne() {
        assertThatThrownBy(() -> service.getStatusHistory("livingroom", 0))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    private static DeviceStatusEvent statusEvent(Long id, String deviceId, DeviceStatus status, String timestamp) {
        DeviceStatusEvent event = new DeviceStatusEvent();
        event.setId(id);
        event.setDeviceId(deviceId);
        event.setStatus(status);
        event.setTimestamp(Instant.parse(timestamp));
        return event;
    }

    private static Reading reading(Long id, String deviceId, String timestamp, Double temperature) {
        Reading reading = new Reading();
        reading.setId(id);
        reading.setDeviceId(deviceId);
        reading.setTimestamp(Instant.parse(timestamp));
        reading.setTemperature(temperature);
        return reading;
    }
}
