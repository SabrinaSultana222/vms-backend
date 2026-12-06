package com.vms.backend.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String VALID_SECRET = "test-secret-key-that-is-at-least-32-bytes-long!";

    @Test
    @DisplayName("Throws clear IllegalStateException when JWT secret is missing or blank")
    void constructor_missingOrBlankSecret_throwsIllegalStateException() {
        assertThatThrownBy(() -> new JwtService(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("VMS_JWT_SECRET");

        assertThatThrownBy(() -> new JwtService("   "))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("VMS_JWT_SECRET");
    }

    @Test
    @DisplayName("Throws clear IllegalStateException when JWT secret is shorter than 32 bytes")
    void constructor_shortSecret_throwsIllegalStateException() {
        assertThatThrownBy(() -> new JwtService("too-short-secret"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }

    @Test
    @DisplayName("Generates and validates token when secret is valid")
    void generateAndValidateToken_validSecret_succeeds() {
        JwtService jwtService = new JwtService(VALID_SECRET);
        String token = jwtService.generateToken("admin@vms.test");

        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(jwtService.extractSubject(token)).isEqualTo("admin@vms.test");
    }
}
