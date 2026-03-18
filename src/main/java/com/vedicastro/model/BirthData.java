package com.vedicastro.model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Immutable value object representing the birth data needed to cast a Vedic chart.
 */
public record BirthData(
    String name,
    LocalDate date,
    LocalTime time,
    String locationName,
    double latitude,
    double longitude,
    double utcOffsetHours
) {

    public BirthData {
        if (name == null || name.isBlank())  throw new IllegalArgumentException("Name is required");
        if (date == null)                    throw new IllegalArgumentException("Birth date is required");
        if (time == null)                    throw new IllegalArgumentException("Birth time is required");
        if (locationName == null)            throw new IllegalArgumentException("Location is required");
        if (latitude < -90 || latitude > 90) throw new IllegalArgumentException("Invalid latitude");
        if (longitude < -180 || longitude > 180) throw new IllegalArgumentException("Invalid longitude");
    }

    /** Julian Day Number for the birth moment (UT). Used by astronomical engines. */
    public double julianDay() {
        double utHours = time.getHour() + time.getMinute() / 60.0
                        + time.getSecond() / 3600.0 - utcOffsetHours;

        int y = date.getYear();
        int m = date.getMonthValue();
        double d = date.getDayOfMonth() + utHours / 24.0;

        if (m <= 2) { y--; m += 12; }

        int a = y / 100;
        int b = 2 - a + a / 4;

        return Math.floor(365.25 * (y + 4716))
             + Math.floor(30.6001 * (m + 1))
             + d + b - 1524.5;
    }

    @Override
    public String toString() {
        return "%s — %s %s (%.4f, %.4f) UTC%+.1f"
            .formatted(name, date, time, latitude, longitude, utcOffsetHours);
    }
}
