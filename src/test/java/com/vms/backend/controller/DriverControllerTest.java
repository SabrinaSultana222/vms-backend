package com.vms.backend.controller;

import com.vms.backend.config.SecurityConfig;
import com.vms.backend.config.WebConfig;
import com.vms.backend.dto.DriverRequest;
import com.vms.backend.dto.DriverResponse;
import com.vms.backend.dto.PageResponse;
import com.vms.backend.entity.DriverStatus;
import com.vms.backend.exception.DriverAlreadyAssignedException;
import com.vms.backend.exception.DuplicateLicenseNumberException;
import com.vms.backend.exception.GlobalExceptionHandler;
import com.vms.backend.exception.ResourceNotFoundException;
import com.vms.backend.security.JwtAuthFilter;
import com.vms.backend.security.JwtService;
import com.vms.backend.service.DriverService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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

@WebMvcTest(DriverController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class, WebConfig.class, JwtAuthFilter.class})
class DriverControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DriverService driverService;

    @MockitoBean
    private JwtService jwtService;

    private static final String VALID_DRIVER_JSON = """
            {
              "fullName": "John Doe",
              "phone": "+1234567890",
              "email": "john@example.com",
              "licenseNumber": "DL-998877",
              "licenseExpiryDate": "2028-12-31",
              "status": "ACTIVE"
            }
            """;

    private final DriverResponse sampleResponse = new DriverResponse(
            1L,
            "John Doe",
            "+1234567890",
            "john@example.com",
            "DL-998877",
            LocalDate.of(2028, 12, 31),
            DriverStatus.ACTIVE
    );

    @Nested
    @DisplayName("Create Driver Endpoints (POST /api/drivers)")
    class CreateDriverTests {

        @Test
        @DisplayName("POST /api/drivers returns 201 Created on success")
        void createDriver_success_returns201() throws Exception {
            when(driverService.createDriver(any(DriverRequest.class))).thenReturn(sampleResponse);

            mockMvc.perform(post("/api/drivers")
                            .with(user("testuser").roles("USER"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_DRIVER_JSON))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(1L))
                    .andExpect(jsonPath("$.fullName").value("John Doe"))
                    .andExpect(jsonPath("$.phone").value("+1234567890"))
                    .andExpect(jsonPath("$.email").value("john@example.com"))
                    .andExpect(jsonPath("$.licenseNumber").value("DL-998877"))
                    .andExpect(jsonPath("$.licenseExpiryDate").value("2028-12-31"))
                    .andExpect(jsonPath("$.status").value("ACTIVE"));

            verify(driverService).createDriver(any(DriverRequest.class));
        }

        @Test
        @DisplayName("POST /api/drivers returns 400 Bad Request when validation fails")
        void createDriver_invalidPayload_returns400() throws Exception {
            String invalidJson = """
                    {
                      "fullName": "",
                      "phone": "",
                      "email": "not-an-email",
                      "licenseNumber": "",
                      "status": null
                    }
                    """;

            mockMvc.perform(post("/api/drivers")
                            .with(user("testuser").roles("USER"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidJson))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.error").value("Bad Request"))
                    .andExpect(jsonPath("$.path").value("/api/drivers"));
        }

        @Test
        @DisplayName("POST /api/drivers returns 409 Conflict when licenseNumber is duplicate")
        void createDriver_duplicateLicense_returns409() throws Exception {
            when(driverService.createDriver(any(DriverRequest.class)))
                    .thenThrow(DuplicateLicenseNumberException.forLicenseNumber("DL-998877"));

            mockMvc.perform(post("/api/drivers")
                            .with(user("testuser").roles("USER"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_DRIVER_JSON))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.error").value("Conflict"))
                    .andExpect(jsonPath("$.message").value("Driver already exists with license number: DL-998877"))
                    .andExpect(jsonPath("$.path").value("/api/drivers"));
        }

        @Test
        @DisplayName("POST /api/drivers returns 401 Unauthorized without JWT")
        void createDriver_unauthenticated_returns401() throws Exception {
            mockMvc.perform(post("/api/drivers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_DRIVER_JSON))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("List Drivers Endpoints (GET /api/drivers)")
    class ListDriverTests {

        @Test
        @DisplayName("GET /api/drivers returns 200 OK with paged drivers")
        void getAllDrivers_success_returns200() throws Exception {
            PageResponse<DriverResponse> pageResponse = new PageResponse<>(
                    List.of(sampleResponse),
                    0,
                    10,
                    1L,
                    1
            );
            when(driverService.getDrivers(null, (String) null, "id", "asc", 0, 10))
                    .thenReturn(pageResponse);

            mockMvc.perform(get("/api/drivers")
                            .with(user("testuser").roles("USER")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)))
                    .andExpect(jsonPath("$.content[0].fullName").value("John Doe"))
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(10))
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.totalPages").value(1));

            verify(driverService).getDrivers(null, (String) null, "id", "asc", 0, 10);
        }

        @Test
        @DisplayName("GET /api/drivers with search query and status returns 200 OK")
        void getAllDrivers_withQueryAndStatus_returns200() throws Exception {
            PageResponse<DriverResponse> pageResponse = new PageResponse<>(
                    List.of(sampleResponse),
                    0,
                    10,
                    1L,
                    1
            );
            when(driverService.getDrivers("John", "ACTIVE", "fullName", "desc", 0, 10))
                    .thenReturn(pageResponse);

            mockMvc.perform(get("/api/drivers")
                            .param("q", "John")
                            .param("status", "ACTIVE")
                            .param("sortBy", "fullName")
                            .param("sortDir", "desc")
                            .with(user("testuser").roles("USER")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)))
                    .andExpect(jsonPath("$.content[0].fullName").value("John Doe"));

            verify(driverService).getDrivers("John", "ACTIVE", "fullName", "desc", 0, 10);
        }

        @Test
        @DisplayName("GET /api/drivers returns 400 Bad Request on invalid sortBy")
        void getAllDrivers_invalidSortBy_returns400() throws Exception {
            when(driverService.getDrivers(null, (String) null, "invalidField", "asc", 0, 10))
                    .thenThrow(new IllegalArgumentException("Invalid sortBy field: 'invalidField'"));

            mockMvc.perform(get("/api/drivers")
                            .param("sortBy", "invalidField")
                            .with(user("testuser").roles("USER")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message").value(containsString("Invalid sortBy field: 'invalidField'")));
        }

        @Test
        @DisplayName("GET /api/drivers returns 401 Unauthorized without JWT")
        void getAllDrivers_unauthenticated_returns401() throws Exception {
            mockMvc.perform(get("/api/drivers"))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("Get Driver By ID Endpoints (GET /api/drivers/{id})")
    class GetDriverByIdTests {

        @Test
        @DisplayName("GET /api/drivers/{id} returns 200 OK when found")
        void getDriverById_found_returns200() throws Exception {
            when(driverService.getDriverById(1L)).thenReturn(sampleResponse);

            mockMvc.perform(get("/api/drivers/1")
                            .with(user("testuser").roles("USER")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1L))
                    .andExpect(jsonPath("$.fullName").value("John Doe"))
                    .andExpect(jsonPath("$.licenseNumber").value("DL-998877"));

            verify(driverService).getDriverById(1L);
        }

        @Test
        @DisplayName("GET /api/drivers/{id} returns 404 Not Found when not found")
        void getDriverById_notFound_returns404() throws Exception {
            when(driverService.getDriverById(99L))
                    .thenThrow(new ResourceNotFoundException("Driver not found with id: 99"));

            mockMvc.perform(get("/api/drivers/99")
                            .with(user("testuser").roles("USER")))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message").value("Driver not found with id: 99"));

            verify(driverService).getDriverById(99L);
        }
    }

    @Nested
    @DisplayName("Update Driver Endpoints (PUT /api/drivers/{id})")
    class UpdateDriverTests {

        @Test
        @DisplayName("PUT /api/drivers/{id} returns 200 OK on success")
        void updateDriver_success_returns200() throws Exception {
            DriverResponse updatedResponse = new DriverResponse(
                    1L,
                    "John Updated",
                    "+1112223333",
                    "john.updated@example.com",
                    "DL-998877",
                    LocalDate.of(2029, 1, 1),
                    DriverStatus.ACTIVE
            );

            when(driverService.updateDriver(eq(1L), any(DriverRequest.class))).thenReturn(updatedResponse);

            mockMvc.perform(put("/api/drivers/1")
                            .with(user("testuser").roles("USER"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_DRIVER_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.fullName").value("John Updated"))
                    .andExpect(jsonPath("$.phone").value("+1112223333"));

            verify(driverService).updateDriver(eq(1L), any(DriverRequest.class));
        }

        @Test
        @DisplayName("PUT /api/drivers/{id} returns 404 Not Found when driver does not exist")
        void updateDriver_notFound_returns404() throws Exception {
            when(driverService.updateDriver(eq(99L), any(DriverRequest.class)))
                    .thenThrow(new ResourceNotFoundException("Driver not found with id: 99"));

            mockMvc.perform(put("/api/drivers/99")
                            .with(user("testuser").roles("USER"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_DRIVER_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message").value("Driver not found with id: 99"));
        }

        @Test
        @DisplayName("PUT /api/drivers/{id} returns 409 Conflict on duplicate licenseNumber")
        void updateDriver_duplicateLicense_returns409() throws Exception {
            when(driverService.updateDriver(eq(1L), any(DriverRequest.class)))
                    .thenThrow(DuplicateLicenseNumberException.forLicenseNumber("DL-998877"));

            mockMvc.perform(put("/api/drivers/1")
                            .with(user("testuser").roles("USER"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_DRIVER_JSON))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.message").value("Driver already exists with license number: DL-998877"));
        }
    }

    @Nested
    @DisplayName("Delete Driver Endpoints (DELETE /api/drivers/{id})")
    class DeleteDriverTests {

        @Test
        @DisplayName("DELETE /api/drivers/{id} returns 204 No Content on success")
        void deleteDriver_success_returns204() throws Exception {
            doNothing().when(driverService).deleteDriver(1L);

            mockMvc.perform(delete("/api/drivers/1")
                            .with(user("testuser").roles("USER")))
                    .andExpect(status().isNoContent());

            verify(driverService).deleteDriver(1L);
        }

        @Test
        @DisplayName("DELETE /api/drivers/{id} returns 404 Not Found when driver does not exist")
        void deleteDriver_notFound_returns404() throws Exception {
            doThrow(new ResourceNotFoundException("Driver not found with id: 99"))
                    .when(driverService).deleteDriver(99L);

            mockMvc.perform(delete("/api/drivers/99")
                            .with(user("testuser").roles("USER")))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message").value("Driver not found with id: 99"));

            verify(driverService).deleteDriver(99L);
        }

        @Test
        @DisplayName("DELETE /api/drivers/{id} returns 409 Conflict when driver is assigned to a vehicle")
        void deleteDriver_assignedToVehicle_returns409() throws Exception {
            doThrow(new DriverAlreadyAssignedException("Cannot delete driver: driver is currently assigned to a vehicle"))
                    .when(driverService).deleteDriver(1L);

            mockMvc.perform(delete("/api/drivers/1")
                            .with(user("testuser").roles("USER")))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.error").value("Conflict"))
                    .andExpect(jsonPath("$.message").value("Cannot delete driver: driver is currently assigned to a vehicle"))
                    .andExpect(jsonPath("$.path").value("/api/drivers/1"));

            verify(driverService).deleteDriver(1L);
        }
    }
}
