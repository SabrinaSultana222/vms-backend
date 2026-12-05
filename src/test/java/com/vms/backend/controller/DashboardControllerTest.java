package com.vms.backend.controller;

import com.vms.backend.config.SecurityConfig;
import com.vms.backend.config.WebConfig;
import com.vms.backend.dto.DashboardSummaryResponse;
import com.vms.backend.exception.GlobalExceptionHandler;
import com.vms.backend.security.JwtAuthFilter;
import com.vms.backend.security.JwtService;
import com.vms.backend.service.DashboardService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DashboardController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class, WebConfig.class, JwtAuthFilter.class})
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DashboardService dashboardService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    @DisplayName("GET /api/dashboard/summary returns 200 OK with summary fields when authenticated")
    void getSummary_authenticated_returns200() throws Exception {
        DashboardSummaryResponse response = new DashboardSummaryResponse(
                10L,
                6L,
                2L,
                2L,
                8L,
                1L,
                3L,
                15L,
                new BigDecimal("2450.75"),
                4L
        );
        when(dashboardService.getSummary()).thenReturn(response);

        mockMvc.perform(get("/api/dashboard/summary")
                        .with(user("admin@vms.test"))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVehicles").value(10))
                .andExpect(jsonPath("$.activeVehicles").value(6))
                .andExpect(jsonPath("$.inactiveVehicles").value(2))
                .andExpect(jsonPath("$.maintenanceVehicles").value(2))
                .andExpect(jsonPath("$.totalDrivers").value(8))
                .andExpect(jsonPath("$.expiredDocuments").value(1))
                .andExpect(jsonPath("$.expiringSoonDocuments").value(3))
                .andExpect(jsonPath("$.totalMaintenanceRecords").value(15))
                .andExpect(jsonPath("$.totalMaintenanceCost").value(2450.75))
                .andExpect(jsonPath("$.maintenanceCountLast30Days").value(4));

        verify(dashboardService).getSummary();
    }

    @Test
    @DisplayName("GET /api/dashboard/summary returns 401 Unauthorized without authentication")
    void getSummary_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Authentication required"))
                .andExpect(jsonPath("$.path").value("/api/dashboard/summary"));

        verifyNoInteractions(dashboardService);
    }
}
