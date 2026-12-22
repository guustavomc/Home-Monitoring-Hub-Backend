package com.backend.home_monitoring_hub.device;

import com.backend.home_monitoring_hub.reading.ReadingResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DeviceController.class)
class DeviceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DeviceService service;

    private final ReadingResponse sampleReading = new ReadingResponse(
            1L, "livingroom", Instant.parse("2026-12-18T11:20:00Z"), 24.5, 61.2, 340.0, 1013.4, 12.3);

    private final DeviceSummaryResponse sampleSummary = new DeviceSummaryResponse(
            "livingroom", "online", Instant.parse("2026-12-18T11:15:00Z"), sampleReading);

    @Test
    void listsAllDevicesWithSummaries() throws Exception {
        when(service.getDevices()).thenReturn(List.of(sampleSummary));

        mockMvc.perform(get("/api/devices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].deviceId").value("livingroom"))
                .andExpect(jsonPath("$[0].status").value("online"))
                .andExpect(jsonPath("$[0].statusChangedAt").value("2026-12-18T11:15:00Z"))
                .andExpect(jsonPath("$[0].latestReading.temperature").value(24.5));
    }

    @Test
    void returnsSingleDeviceSummary() throws Exception {
        when(service.getDevice("livingroom")).thenReturn(Optional.of(sampleSummary));

        mockMvc.perform(get("/api/devices/livingroom"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deviceId").value("livingroom"))
                .andExpect(jsonPath("$.status").value("online"));
    }

    @Test
    void returns404WhenDeviceIsUnknown() throws Exception {
        when(service.getDevice("missing")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/devices/missing"))
                .andExpect(status().isNotFound());
    }

    @Test
    void statusHistoryUsesDefaultLimit() throws Exception {
        DeviceStatusEventResponse event = new DeviceStatusEventResponse(
                10L, "livingroom", DeviceStatus.ONLINE, Instant.parse("2026-12-18T11:15:00Z"));
        when(service.getStatusHistory("livingroom", DeviceService.DEFAULT_LIMIT)).thenReturn(List.of(event));

        mockMvc.perform(get("/api/devices/livingroom/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].status").value("online"))
                .andExpect(jsonPath("$[0].timestamp").value("2026-12-18T11:15:00Z"));

        verify(service).getStatusHistory("livingroom", DeviceService.DEFAULT_LIMIT);
    }

    @Test
    void statusHistoryPassesCustomLimitAndRejectsInvalidLimit() throws Exception {
        when(service.getStatusHistory("livingroom", 5)).thenReturn(List.of());
        when(service.getStatusHistory("livingroom", 0))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be at least 1"));

        mockMvc.perform(get("/api/devices/livingroom/status").param("limit", "5"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/devices/livingroom/status").param("limit", "0"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/devices/livingroom/status").param("limit", "abc"))
                .andExpect(status().isBadRequest());
    }
}
