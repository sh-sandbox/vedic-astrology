package com.vedicastro.engine;

/**
 * Calculates the Lagna (Ascendant) and house cusps.
 *
 * System used: Whole Sign Houses — the standard in Vedic (Parashari) astrology.
 * Each house is exactly one rashi (30°), starting from the lagna sign.
 *
 * Ascendant algorithm: Meeus Ch. 14 — RAMC + obliquity + latitude.
 */
public final class HouseCalculator {

    private HouseCalculator() {}

    /**
     * Computes the tropical ascendant longitude in degrees.
     *
     * @param jde       Julian Ephemeris Day (UT)
     * @param latitude  Geographic latitude (degrees, north positive)
     * @param longitude Geographic longitude (degrees, east positive)
     * @return Tropical ascendant longitude [0, 360)
     */
    public static double ascendant(double jde, double latitude, double longitude) {
        double T    = (jde - 2451545.0) / 36525.0;

        // Mean sidereal time at Greenwich (degrees)
        double theta0 = 280.46061837
                       + 360.98564736629 * (jde - 2451545.0)
                       + 0.000387933 * T * T
                       - T * T * T / 38710000.0;
        theta0 = norm360(theta0);

        // Local sidereal time (RAMC) in degrees
        double ramc = norm360(theta0 + longitude);

        // True obliquity of the ecliptic (Meeus Ch. 22)
        double eps0 = 23.0 + 26.0/60.0 + 21.448/3600.0
                     - (4680.93/3600.0) * T / 100.0
                     - (1.55/3600.0) * (T/100.0) * (T/100.0)
                     + (1999.25/3600.0) * (T/100.0) * (T/100.0) * (T/100.0);
        double eps  = Math.toRadians(eps0);
        double ramcR = Math.toRadians(ramc);
        double latR  = Math.toRadians(latitude);

        // Ascendant formula (Placidus colure / standard):
        // asc = atan2(cos(RAMC), -sin(RAMC)*cos(ε) - tan(lat)*sin(ε))
        double y = Math.cos(ramcR);
        double x = -Math.sin(ramcR) * Math.cos(eps) - Math.tan(latR) * Math.sin(eps);
        double asc = Math.toDegrees(Math.atan2(y, x));
        return norm360(asc);
    }

    /**
     * Returns 12 Whole-Sign house cusp longitudes (sidereal) in degrees.
     * Index 0 = house 1 (lagna sign start = 0° of lagna rashi).
     *
     * @param siderealAsc Sidereal ascendant longitude (degrees)
     */
    public static double[] wholeSignCusps(double siderealAsc) {
        int lagnaSignIdx = (int)(siderealAsc / 30.0);  // 0-indexed
        double[] cusps = new double[12];
        for (int i = 0; i < 12; i++) {
            cusps[i] = norm360((lagnaSignIdx + i) * 30.0);
        }
        return cusps;
    }

    /**
     * Returns the house number (1–12, Whole Sign) for a given sidereal longitude,
     * given the lagna sign (1-indexed).
     */
    public static int wholeSignHouse(double siderealLon, int lagnaSignNumber) {
        int signNum = (int)(siderealLon / 30.0) + 1;  // 1-indexed sign
        return ((signNum - lagnaSignNumber + 12) % 12) + 1;
    }

    private static double norm360(double d) { return ((d % 360) + 360) % 360; }
}
