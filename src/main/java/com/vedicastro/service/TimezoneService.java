package com.vedicastro.service;

import net.iakovlev.timeshape.TimeZoneEngine;

import java.time.*;
import java.util.Optional;

/**
 * Resolves a timezone from geographic coordinates using the bundled
 * timezone boundary data (no network call needed).
 */
public class TimezoneService {

    private static TimeZoneEngine engine;

    /** Lazy-initialise the engine (loads boundary data on first call, ~100 ms). */
    private static synchronized TimeZoneEngine getEngine() {
        if (engine == null) {
            engine = TimeZoneEngine.initialize();
        }
        return engine;
    }

    /**
     * Returns the UTC offset (hours, possibly fractional) for the given
     * coordinates at the given moment in time, accounting for DST.
     *
     * @param lat         Geographic latitude
     * @param lon         Geographic longitude
     * @param date        Date of the event (for DST resolution)
     * @param time        Local time of the event
     * @return UTC offset in hours (e.g. -5.5 = UTC−5:30)
     */
    public static double utcOffsetAt(double lat, double lon, LocalDate date, LocalTime time) {
        Optional<ZoneId> zoneOpt = getEngine().query(lat, lon);
        if (zoneOpt.isEmpty()) return 0.0;

        ZoneId      zoneId  = zoneOpt.get();
        LocalDateTime ldt   = LocalDateTime.of(date, time);
        ZonedDateTime zdt   = ldt.atZone(zoneId);
        ZoneOffset   offset = zdt.getOffset();
        return offset.getTotalSeconds() / 3600.0;
    }

    /**
     * Returns the ZoneId string (e.g. "America/New_York") for coordinates.
     */
    public static Optional<String> zoneIdName(double lat, double lon) {
        return getEngine().query(lat, lon).map(ZoneId::getId);
    }
}
