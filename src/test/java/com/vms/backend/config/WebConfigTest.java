package com.vms.backend.config;

import com.vms.backend.controller.HealthController;
import com.vms.backend.security.JwtAuthFilter;
import com.vms.backend.security.JwtService;
import com.vms.backend.service.HealthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WebConfigTest {

    @Test
    @DisplayName("Rejects wildcard '*' origin pattern")
    void constructor_wildcardOrigin_throwsIllegalStateException() {
        assertThatThrownBy(() -> new WebConfig("*"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Wildcard '*'");
    }

    @Nested
    @WebMvcTest(HealthController.class)
    @Import({HealthService.class, SecurityConfig.class, WebConfig.class, JwtAuthFilter.class})
    class DefaultLocalCorsTests {

        @Autowired
        private MockMvc mockMvc;

        @MockitoBean
        private JwtService jwtService;

        @Test
        @DisplayName("Default CORS allows http://localhost:* and Authorization header for GET/POST/PUT/DELETE/OPTIONS")
        void preflight_localhostOrigin_allowedWithExpectedMethodsAndAuthorizationHeader() throws Exception {
            mockMvc.perform(options("/api/health")
                            .header(HttpHeaders.ORIGIN, "http://localhost:54321")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization"))
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:54321"))
                    .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, containsString("Authorization")));

            for (String method : new String[]{"GET", "POST", "PUT", "DELETE"}) {
                mockMvc.perform(options("/api/health")
                                .header(HttpHeaders.ORIGIN, "http://localhost:54321")
                                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, method))
                        .andExpect(status().isOk())
                        .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString(method)));
            }
        }

        @Test
        @DisplayName("Default CORS rejects non-localhost origins")
        void preflight_nonLocalhostOrigin_rejected() throws Exception {
            mockMvc.perform(options("/api/health")
                            .header(HttpHeaders.ORIGIN, "https://untrusted.example.com")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                    .andExpect(status().isForbidden())
                    .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
        }

        @Test
        @DisplayName("GET /api/health remains public with CORS headers for allowed origin")
        void getHealth_publicAndAllowsConfiguredOrigin() throws Exception {
            mockMvc.perform(get("/api/health")
                            .header(HttpHeaders.ORIGIN, "http://localhost:8081"))
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:8081"));
        }
    }

    @Nested
    @WebMvcTest(HealthController.class)
    @Import({HealthService.class, SecurityConfig.class, WebConfig.class, JwtAuthFilter.class})
    @TestPropertySource(properties = "vms.cors.allowed-origins=https://vms.example.com, https://admin.example.com")
    class ConfiguredOriginsCorsTests {

        @Autowired
        private MockMvc mockMvc;

        @MockitoBean
        private JwtService jwtService;

        @Test
        @DisplayName("Configured comma-separated origins are allowed and localhost is rejected")
        void preflight_configuredOrigins_allowsExactMatchesOnly() throws Exception {
            mockMvc.perform(options("/api/health")
                            .header(HttpHeaders.ORIGIN, "https://admin.example.com")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PUT")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization"))
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://admin.example.com"))
                    .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, containsString("Authorization")));

            mockMvc.perform(options("/api/health")
                            .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                    .andExpect(status().isForbidden())
                    .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
        }
    }
}
