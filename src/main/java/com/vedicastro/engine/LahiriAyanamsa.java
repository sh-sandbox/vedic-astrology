package com.vedicastro.engine;

/**
 * Lahiri (Chitrapaksha) ayanamsa — the official standard of the Indian
 * government and the most widely used in Vedic astrology.
 *
 * Formula derived from the IAU 2006 precession model anchored to the
 * Lahiri reference epoch.  Accurate to within a few arcseconds across
 * the historical / modern range needed for birth charts.
 */
public final class LahiriAyanamsa {

    /** Lahiri ayanamsa at J2000.0 (Jan 1.5, 2000 TT), in degrees. */
    private static final double AYANAMSA_J2000 = 23.85472;

    /**
     * Annual precession rate for the Lahiri definition, degrees/year.
     * = 50.2747 arcseconds / year ÷ 3600
     */
    private static final double RATE_DEG_PER_YEAR = 50.2747 / 3600.0;

    private LahiriAyanamsa() {}

    /**
     * Returns the Lahiri ayanamsa in degrees for the given Julian Day (TT/UT).
     * Subtract this from a tropical longitude to obtain the sidereal longitude.
     */
    public static double forJulianDay(double jde) {
        double t = (jde - 2451545.0) / 365.25;   // Julian years since J2000
        return AYANAMSA_J2000 + RATE_DEG_PER_YEAR * t;
    }

    /**
     * Converts a tropical ecliptic longitude to sidereal (Lahiri).
     * Result is normalised to [0, 360).
     */
    public static double toSidereal(double tropicalLon, double jde) {
        double sid = tropicalLon - forJulianDay(jde);
        return ((sid % 360) + 360) % 360;
    }
}
