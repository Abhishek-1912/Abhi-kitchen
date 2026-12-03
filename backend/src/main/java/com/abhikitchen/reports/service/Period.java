package com.abhikitchen.reports.service;

import com.abhikitchen.common.error.ApiException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import org.springframework.http.HttpStatus;

/** Whole days in Indian time, both ends included. */
public record Period(LocalDate from, LocalDate to) {

    public static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private static final int LONGEST = 400;

    /** The last 30 days unless told otherwise. */
    public static Period of(LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now(ZONE);
        LocalDate start = from != null ? from : end.minusDays(29);
        if (end.isBefore(start) || ChronoUnit.DAYS.between(start, end) >= LONGEST) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PERIOD",
                    "Choose a start and end date at most " + LONGEST + " days apart");
        }
        return new Period(start, end);
    }

    OffsetDateTime start() {
        return from.atStartOfDay(ZONE).toOffsetDateTime();
    }

    OffsetDateTime end() {
        return to.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime();
    }
}
