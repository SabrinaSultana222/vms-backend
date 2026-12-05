package com.vms.backend.controller;

import com.vms.backend.config.SecurityConfig;
import com.vms.backend.config.WebConfig;
import com.vms.backend.dto.MaintenanceRecordRequest;
import com.vms.backend.dto.MaintenanceRecordResponse;
import com.vms.backend.dto.PageResponse;
import com.vms.backend.exception.GlobalExceptionHandler;
import com.vms.backend.exception.ResourceNotFoundException;
import com.vms.backend.security.JwtAuthFilter;
import com.vms.backend.security.JwtService;
import com.vms.backend.service.MaintenanceService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MaintenanceController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class, WebConfig.class, JwtAuthFilter.class})
class MaintenanceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MaintenanceService maintenanceService;

    @MockitoBean
    private JwtService jwtService;

    private static final String VALID_JSON = """
            {
              "serviceDate": "2026-05-10",
              "type": "Oil Change",
              "cost": 150.00,
              "workshopVendor": "Metro Garage",
              "notes": "Synthetic 5W-30"
            }
            """;

    private final MaintenanceRecordResponse sampleResponse = new MaintenanceRecordResponse(
            10L,
            1L,
            "DHK-11-2233",
            LocalDate.of(2026, 5, 10),
            "Oil Change",
            new BigDecimal("150.00"),
            "Metro Garage",
            "Synthetic 5W-30"
    );

    @Nested
    @DisplayName("POST /api/vehicles/{vehicleId}/maintenance")
    class CreateTests {

        @Test
        @DisplayName("returns 201 Created on valid payload")
        void create_success_returns201() throws Exception {
            when(maintenanceService.createMaintenanceRecord(eq(1L), any(MaintenanceRecordRequest.class)))
                    .thenReturn(sampleResponse);

            mockMvc.perform(post("/api/vehicles/1/maintenance")
                            .with(user("admin@vms.test"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_JSON))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(10L))
                    .andExpect(jsonPath("$.vehicleId").value(1L))
                    .andExpect(jsonPath("$.serviceDate").value("2026-05-10"))
                    .andExpect(jsonPath("$.type").value("Oil Change"))
                    .andExpect(jsonPath("$.cost").value(150.00))
                    .andExpect(jsonPath("$.workshopVendor").value("Metro Garage"))
                    .andExpect(jsonPath("$.notes").value("Synthetic 5W-30"));

            verify(maintenanceService).createMaintenanceRecord(eq(1L), any(MaintenanceRecordRequest.class));
        }

        @Test
        @DisplayName("returns 400 Bad Request when negative cost or missing fields")
        void create_invalidPayload_returns400() throws Exception {
            String invalidJson = """
                    {
                      "serviceDate": null,
                      "type": "",
                      "cost": -10,
                      "workshopVendor": ""
                    }
                    """;

            mockMvc.perform(post("/api/vehicles/1/maintenance")
                            .with(user("admin@vms.test"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidJson))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.error").value("Bad Request"))
                    .andExpect(jsonPath("$.path").value("/api/vehicles/1/maintenance"));
        }

        @Test
        @DisplayName("returns 404 Not Found when vehicle does not exist")
        void create_unknownVehicle_returns404() throws Exception {
            when(maintenanceService.createMaintenanceRecord(eq(99L), any(MaintenanceRecordRequest.class)))
                    .thenThrow(new ResourceNotFoundException("Vehicle not found with id: 99"));

            mockMvc.perform(post("/api/vehicles/99/maintenance")
                            .with(user("admin@vms.test"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message").value("Vehicle not found with id: 99"));
        }

        @Test
        @DisplayName("returns 401 Unauthorized without token")
        void create_unauthenticated_returns401() throws Exception {
            mockMvc.perform(post("/api/vehicles/1/maintenance")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_JSON))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("GET /api/vehicles/{vehicleId}/maintenance")
    class HistoryTests {

        @Test
        @DisplayName("returns 200 OK with paged maintenance history")
        void getHistory_success_returns200() throws Exception {
            PageResponse<MaintenanceRecordResponse> paged = new PageResponse<>(List.of(sampleResponse), 0, 10, 1L, 1);
            when(maintenanceService.getMaintenanceHistory(1L, 0, 10)).thenReturn(paged);

            mockMvc.perform(get("/api/vehicles/1/maintenance")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)))
                    .andExpect(jsonPath("$.content[0].id").value(10L))
                    .andExpect(jsonPath("$.content[0].serviceDate").value("2026-05-10"))
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(10))
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.totalPages").value(1));

            verify(maintenanceService).getMaintenanceHistory(1L, 0, 10);
        }

        @Test
        @DisplayName("passes custom page and size query params")
        void getHistory_customPaging_returns200() throws Exception {
            PageResponse<MaintenanceRecordResponse> paged = new PageResponse<>(List.of(sampleResponse), 1, 5, 6L, 2);
            when(maintenanceService.getMaintenanceHistory(1L, 1, 5)).thenReturn(paged);

            mockMvc.perform(get("/api/vehicles/1/maintenance")
                            .param("page", "1")
                            .param("size", "5")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.page").value(1))
                    .andExpect(jsonPath("$.size").value(5));

            verify(maintenanceService).getMaintenanceHistory(1L, 1, 5);
        }

        @Test
        @DisplayName("returns 400 Bad Request when pagination params are invalid")
        void getHistory_invalidPaging_returns400() throws Exception {
            when(maintenanceService.getMaintenanceHistory(1L, -1, 10))
                    .thenThrow(new IllegalArgumentException("Page index must not be less than zero"));

            mockMvc.perform(get("/api/vehicles/1/maintenance")
                            .param("page", "-1")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message").value(containsString("Page index")));
        }

        @Test
        @DisplayName("returns 404 Not Found when vehicle does not exist")
        void getHistory_unknownVehicle_returns404() throws Exception {
            when(maintenanceService.getMaintenanceHistory(99L, 0, 10))
                    .thenThrow(new ResourceNotFoundException("Vehicle not found with id: 99"));

            mockMvc.perform(get("/api/vehicles/99/maintenance")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }

        @Test
        @DisplayName("returns 401 Unauthorized without token")
        void getHistory_unauthenticated_returns401() throws Exception {
            mockMvc.perform(get("/api/vehicles/1/maintenance"))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("PUT /api/maintenance/{id}")
    class UpdateTests {

        @Test
        @DisplayName("returns 200 OK with updated record")
        void update_success_returns200() throws Exception {
            when(maintenanceService.updateMaintenanceRecord(eq(10L), any(MaintenanceRecordRequest.class)))
                    .thenReturn(sampleResponse);

            mockMvc.perform(put("/api/maintenance/10")
                            .with(user("admin@vms.test"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(10L))
                    .andExpect(jsonPath("$.type").value("Oil Change"));

            verify(maintenanceService).updateMaintenanceRecord(eq(10L), any(MaintenanceRecordRequest.class));
        }

        @Test
        @DisplayName("returns 404 Not Found when maintenance record does not exist")
        void update_notFound_returns404() throws Exception {
            when(maintenanceService.updateMaintenanceRecord(eq(99L), any(MaintenanceRecordRequest.class)))
                    .thenThrow(new ResourceNotFoundException("Maintenance record not found with id: 99"));

            mockMvc.perform(put("/api/maintenance/99")
                            .with(user("admin@vms.test"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }

        @Test
        @DisplayName("returns 400 Bad Request when request body is invalid")
        void update_invalidPayload_returns400() throws Exception {
            String invalidJson = """
                    {
                      "serviceDate": "2026-05-10",
                      "type": "Oil Change",
                      "cost": -5.00,
                      "workshopVendor": "Metro Garage"
                    }
                    """;

            mockMvc.perform(put("/api/maintenance/10")
                            .with(user("admin@vms.test"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidJson))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }
    }

    @Nested
    @DisplayName("DELETE /api/maintenance/{id}")
    class DeleteTests {

        @Test
        @DisplayName("returns 204 No Content on success")
        void delete_success_returns204() throws Exception {
            doNothing().when(maintenanceService).deleteMaintenanceRecord(10L);

            mockMvc.perform(delete("/api/maintenance/10")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isNoContent());

            verify(maintenanceService).deleteMaintenanceRecord(10L);
        }

        @Test
        @DisplayName("returns 404 Not Found when maintenance record does not exist")
        void delete_notFound_returns404() throws Exception {
            doThrow(new ResourceNotFoundException("Maintenance record not found with id: 99"))
                    .when(maintenanceService).deleteMaintenanceRecord(99L);

            mockMvc.perform(delete("/api/maintenance/99")
                            .with(user("admin@vms.test")))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }

        @Test
        @DisplayName("returns 401 Unauthorized without token")
        void delete_unauthenticated_returns401() throws Exception {
            mockMvc.perform(delete("/api/maintenance/10"))
                    .andExpect(status().isUnauthorized());
        }
    }
}
