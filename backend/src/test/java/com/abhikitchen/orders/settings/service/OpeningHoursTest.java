package com.abhikitchen.orders.settings.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class OpeningHoursTest {

    private static boolean open(String from, String to, String now) {
        return OpeningHours.covers(LocalTime.parse(from), LocalTime.parse(to), LocalTime.parse(now));
    }

    @Test
    void sameDayHours() {
        assertThat(open("11:00", "23:00", "11:00")).isTrue();
        assertThat(open("11:00", "23:00", "22:59")).isTrue();
        assertThat(open("11:00", "23:00", "23:00")).isFalse();
        assertThat(open("11:00", "23:00", "10:59")).isFalse();
    }

    @Test
    void hoursThatRunPastMidnight() {
        assertThat(open("11:00", "00:30", "00:15")).isTrue();
        assertThat(open("11:00", "00:30", "15:00")).isTrue();
        assertThat(open("11:00", "00:30", "00:30")).isFalse();
        assertThat(open("11:00", "00:30", "09:00")).isFalse();
    }

    @Test
    void oneDegreeOfLatitudeIsAbout111Km() {
        assertThat(OpeningHours.distanceKm(12, 77, 13, 77)).isCloseTo(111.2, within(0.2));
    }
}
