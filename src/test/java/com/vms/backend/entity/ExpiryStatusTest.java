package com.vms.backend.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExpiryStatusTest {

    private final LocalDate today = LocalDate.of(2026, 6, 1);

    @Test
    @DisplayName("returns EXPIRED when expiryDate is before today")
    void beforeToday_returnsExpired() {
        assertThat(ExpiryStatus.compute(today.minusDays(1), today)).isEqualTo(ExpiryStatus.EXPIRED);
        assertThat(ExpiryStatus.compute(today.minusYears(1), today)).isEqualTo(ExpiryStatus.EXPIRED);
    }

    @Test
    @DisplayName("returns EXPIRING_SOON when expiryDate is today or within 30 days")
    void withinThirtyDays_returnsExpiringSoon() {
        assertThat(ExpiryStatus.compute(today, today)).isEqualTo(ExpiryStatus.EXPIRING_SOON);
        assertThat(ExpiryStatus.compute(today.plusDays(15), today)).isEqualTo(ExpiryStatus.EXPIRING_SOON);
        assertThat(ExpiryStatus.compute(today.plusDays(30), today)).isEqualTo(ExpiryStatus.EXPIRING_SOON);
    }

    @Test
    @DisplayName("returns VALID when expiryDate is more than 30 days away")
    void afterThirtyDays_returnsValid() {
        assertThat(ExpiryStatus.compute(today.plusDays(31), today)).isEqualTo(ExpiryStatus.VALID);
        assertThat(ExpiryStatus.compute(today.plusYears(1), today)).isEqualTo(ExpiryStatus.VALID);
    }

    @Test
    @DisplayName("throws IllegalArgumentException when expiryDate is null")
    void nullExpiryDate_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> ExpiryStatus.compute(null, today))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
