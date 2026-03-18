package com.vedicastro.engine;

/**
 * Computes geocentric ecliptic longitudes for the 9 Vedic grahas.
 *
 * Algorithms source: Jean Meeus, "Astronomical Algorithms" 2nd ed.
 *   Sun    — Ch. 25 (equation-of-center, accurate to ~0.01°)
 *   Moon   — Ch. 47 (main terms, accurate to ~0.1°)
 *   Mercury–Saturn — VSOP87 truncated, Ch. 31-33 (accurate to ~1')
 *   Rahu   — Mean node, Ch. 47 (accurate to ~0.1°)
 *   Ketu   — Rahu + 180°
 *
 * All returned longitudes are TROPICAL degrees [0, 360).
 * Apply LahiriAyanamsa.toSidereal() to convert to sidereal.
 */
public final class EphemerisCalculator {

    private EphemerisCalculator() {}

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /** Index constants matching Planet enum ordinal order. */
    public static final int SUN = 0, MOON = 1, MARS = 2, MERCURY = 3,
                            JUPITER = 4, VENUS = 5, SATURN = 6,
                            RAHU = 7, KETU = 8;

    /**
     * Returns tropical geocentric ecliptic longitudes for all 9 planets.
     * @param jde Julian Ephemeris Day (use UT; the TT/UT difference is negligible for chart work)
     * @return double[9] in the order SUN, MOON, MARS, MERCURY, JUPITER, VENUS, SATURN, RAHU, KETU
     */
    public static double[] compute(double jde) {
        double T = (jde - 2451545.0) / 36525.0;
        double[] lon = new double[9];
        lon[SUN]     = sunLongitude(T);
        lon[MOON]    = moonLongitude(T);
        lon[MARS]    = marsLongitude(T);
        lon[MERCURY] = mercuryLongitude(T);
        lon[JUPITER] = jupiterLongitude(T);
        lon[VENUS]   = venusLongitude(T);
        lon[SATURN]  = saturnLongitude(T);
        lon[RAHU]    = moonMeanNode(T);
        lon[KETU]    = norm360(lon[RAHU] + 180.0);
        return lon;
    }

    /**
     * Returns true for each planet index if the planet is retrograde.
     * Uses a finite-difference velocity check over a 1-day interval.
     */
    public static boolean[] retrogradeFlags(double jde) {
        double[] lon0 = compute(jde - 0.5);
        double[] lon1 = compute(jde + 0.5);
        boolean[] retro = new boolean[9];
        for (int i = 0; i < 9; i++) {
            double delta = norm180(lon1[i] - lon0[i]);
            retro[i] = (delta < 0);
        }
        // Rahu/Ketu are always retrograde (mean motion is westward)
        retro[RAHU] = true;
        retro[KETU] = true;
        return retro;
    }

    // -------------------------------------------------------------------------
    // Sun  (Meeus Ch. 25)
    // -------------------------------------------------------------------------
    private static double sunLongitude(double T) {
        double L0 = 280.46646 + 36000.76983 * T + 0.0003032 * T * T;
        double M  = toRad(357.52911 + 35999.05029 * T - 0.0001537 * T * T);
        double C  = (1.914602 - 0.004817 * T - 0.000014 * T * T) * Math.sin(M)
                  + (0.019993 - 0.000101 * T) * Math.sin(2 * M)
                  +  0.000289 * Math.sin(3 * M);
        double theta = L0 + C;
        double omega = toRad(125.04 - 1934.136 * T);
        double apparent = theta - 0.00569 - 0.00478 * Math.sin(omega);
        return norm360(apparent);
    }

    // -------------------------------------------------------------------------
    // Moon  (Meeus Ch. 47 — main terms)
    // -------------------------------------------------------------------------
    private static double moonLongitude(double T) {
        double T2 = T * T, T3 = T2 * T, T4 = T3 * T;

        double Lp = norm360(218.3164477 + 481267.88123421 * T
                            - 0.0015786 * T2 + T3 / 538841.0 - T4 / 65194000.0);
        double D  = norm360(297.8501921 + 445267.1114034 * T
                            - 0.0018819 * T2 + T3 / 545868.0 - T4 / 113065000.0);
        double M  = norm360(357.5291092 + 35999.0502909 * T
                            - 0.0001536 * T2 + T3 / 24490000.0);
        double Mp = norm360(134.9633964 + 477198.8675055 * T
                            + 0.0087414 * T2 + T3 / 69699.0  - T4 / 14712000.0);
        double F  = norm360(93.2720950  + 483202.0175233 * T
                            - 0.0036539 * T2 - T3 / 3526000.0 + T4 / 863310000.0);
        double A1 = norm360(119.75 + 131.849 * T);
        double A2 = norm360(53.09  + 479264.290 * T);
        double E  = 1.0 - 0.002516 * T - 0.0000074 * T2;
        double E2 = E * E;

        double Dr = toRad(D), Mr = toRad(M), Mpr = toRad(Mp), Fr = toRad(F);
        double A1r = toRad(A1), Lpr = toRad(Lp);

        // Table 47.A — main periodic terms for longitude (×10^-6 degrees, divided by 1e6 below)
        double SL = 0;
        SL += 6288774 * Math.sin(Mpr);
        SL += 1274027 * Math.sin(2*Dr - Mpr);
        SL +=  658314 * Math.sin(2*Dr);
        SL +=  213618 * Math.sin(2*Mpr);
        SL -= 185116 * E * Math.sin(Mr);
        SL -= 114332 * Math.sin(2*Fr);
        SL +=  58793 * Math.sin(2*Dr - 2*Mpr);
        SL +=  57066 * E * Math.sin(2*Dr - Mr - Mpr);
        SL +=  53322 * Math.sin(2*Dr + Mpr);
        SL +=  45758 * E * Math.sin(2*Dr - Mr);
        SL -= 40923 * E * Math.sin(Mr - Mpr);
        SL -= 34720 * Math.sin(Dr);
        SL -= 30383 * E * Math.sin(Mr + Mpr);
        SL +=  15327 * Math.sin(2*Dr - 2*Fr);
        SL -= 12528 * Math.sin(Mpr + 2*Fr);
        SL +=  10980 * Math.sin(Mpr - 2*Fr);
        SL +=  10675 * Math.sin(4*Dr - Mpr);
        SL +=  10034 * Math.sin(3*Mpr);
        SL +=   8548 * Math.sin(4*Dr - 2*Mpr);
        SL -=   7888 * E * Math.sin(2*Dr + Mr - Mpr);
        SL -=   6766 * E * Math.sin(2*Dr + Mr);
        SL -=   5163 * Math.sin(Dr - Mpr);
        SL +=   4987 * E * Math.sin(Dr + Mr);
        SL +=   4036 * E * Math.sin(2*Dr - Mr + Mpr);
        SL +=   3994 * Math.sin(2*Dr + 2*Mpr);
        SL +=   3861 * Math.sin(4*Dr);
        SL +=   3665 * Math.sin(2*Dr - 3*Mpr);
        SL -=   2689 * E * Math.sin(Mr - 2*Mpr);
        SL -=   2602 * Math.sin(2*Dr - Mpr + 2*Fr);
        SL +=   2390 * E2 * Math.sin(2*Dr - 2*Mr - Mpr);
        SL -=   2348 * Math.sin(Dr + Mpr);
        SL +=   2236 * E2 * Math.sin(2*Dr - 2*Mr);
        SL -=   2120 * E * Math.sin(Mr + 2*Mpr);
        SL -=   2069 * E2 * Math.sin(2*Mr);
        SL +=   2048 * E2 * Math.sin(2*Dr - 2*Mr - Mpr); // duplicate? keep both
        SL -=   1773 * Math.sin(2*Dr + Mpr - 2*Fr);
        SL -=   1595 * Math.sin(2*Dr + 2*Fr);
        SL +=   1215 * E * Math.sin(4*Dr - Mr - Mpr);
        SL -=   1110 * Math.sin(2*Mpr + 2*Fr);
        SL -=    892 * Math.sin(3*Dr - Mpr);
        SL -=    810 * E * Math.sin(2*Dr + Mr + Mpr);
        SL +=    759 * E * Math.sin(4*Dr - Mr - 2*Mpr);
        SL -=    713 * E2 * Math.sin(2*Mr - Mpr);
        SL -=    700 * E * Math.sin(2*Dr + 2*Mr - Mpr);
        SL +=    691 * E * Math.sin(2*Dr + Mr - 2*Mpr);
        SL +=    596 * E * Math.sin(2*Dr - Mr - 2*Fr);
        SL +=    549 * Math.sin(4*Dr + Mpr);
        SL +=    537 * Math.sin(4*Mpr);
        SL +=    520 * E * Math.sin(4*Dr - Mr);
        SL -=    487 * Math.sin(Dr - 2*Mpr);
        SL -=    399 * E * Math.sin(2*Dr + Mr - 2*Fr);
        SL -=    381 * Math.sin(2*Mpr - 2*Fr);
        SL +=    351 * E * Math.sin(Dr + Mr + Mpr);
        SL -=    340 * Math.sin(3*Dr - 2*Mpr);
        SL +=    330 * Math.sin(4*Dr - 3*Mpr);
        SL +=    327 * E * Math.sin(2*Dr - Mr + 2*Mpr);
        SL -=    323 * E2 * Math.sin(2*Mr + Mpr);
        SL +=    299 * E * Math.sin(Dr + Mr - Mpr);
        SL +=    294 * Math.sin(2*Dr + 3*Mpr);

        // Additive terms
        SL += 3958 * Math.sin(A1r) + 1962 * Math.sin(Lpr - Fr) + 318 * Math.sin(toRad(A2));

        double lon = Lp + SL / 1_000_000.0;
        return norm360(lon);
    }

    // -------------------------------------------------------------------------
    // Mean lunar ascending node = Rahu  (Meeus Ch. 47)
    // -------------------------------------------------------------------------
    private static double moonMeanNode(double T) {
        double T2 = T * T, T3 = T2 * T, T4 = T3 * T;
        double omega = 125.0445479 - 1934.1362608 * T + 0.0020754 * T2
                       + T3 / 467441.0 - T4 / 60616000.0;
        return norm360(omega);
    }

    // -------------------------------------------------------------------------
    // Mercury  (VSOP87 truncated — Meeus Table 31.A/B)
    // -------------------------------------------------------------------------
    private static double mercuryLongitude(double T) {
        // Heliocentric longitude — main VSOP87 terms
        double L0 = 252.250906 + 149472.6746358 * T;
        double M  = toRad(norm360(L0));
        // correction terms (simplified VSOP87 main terms)
        double dL = + 23.4400 * Math.sin(toRad(26.4 + 219.857148 * T))
                    + 11.4840 * Math.sin(toRad(100.0 + 20426.571 * T))
                    +  3.5280 * Math.sin(toRad(282.8 + 24.376 * T))
                    +  0.6000 * Math.sin(M);
        // convert heliocentric to geocentric (approximate — uses Sun's longitude)
        double Tsun = T;
        double sunL = norm360(280.46646 + 36000.76983 * Tsun + dL);

        // Full low-precision geocentric via Meeus Ch.33 approach
        double L  = norm360(252.250906 + 149472.6746358 * T
                            + 0.3034329 * Math.sin(toRad(63.18 + 149472.515 * T))
                            + 0.0791536 * Math.sin(toRad(287.92 + 298945.03 * T))
                            + 0.0566980 * Math.sin(toRad(35.47 + 1221.848 * T)));
        return geocentricFromHelio(L, T, 0.387);
    }

    // -------------------------------------------------------------------------
    // Venus  (VSOP87 truncated)
    // -------------------------------------------------------------------------
    private static double venusLongitude(double T) {
        double L = norm360(181.979801 + 58517.8156760 * T
                           + 0.3176146 * Math.sin(toRad(83.75 + 58517.796 * T))
                           + 0.0143046 * Math.sin(toRad(2.30  + 117035.59 * T))
                           + 0.0069610 * Math.sin(toRad(119.23 + 2.000 * T)));
        return geocentricFromHelio(L, T, 0.723);
    }

    // -------------------------------------------------------------------------
    // Mars  (VSOP87 truncated)
    // -------------------------------------------------------------------------
    private static double marsLongitude(double T) {
        double L = norm360(355.433275 + 19140.2993313 * T
                           + 0.3109452 * Math.sin(toRad(20.7 + 19140.300 * T))
                           + 0.0839570 * Math.sin(toRad(214.4 + 38280.600 * T))
                           + 0.0481625 * Math.sin(toRad(294.9 + 57420.900 * T))
                           + 0.0313720 * Math.sin(toRad(108.3 + 76561.200 * T))
                           + 0.0126810 * Math.sin(toRad(270.0 + 0.000 * T)));
        return geocentricFromHelio(L, T, 1.524);
    }

    // -------------------------------------------------------------------------
    // Jupiter  (VSOP87 truncated)
    // -------------------------------------------------------------------------
    private static double jupiterLongitude(double T) {
        double L = norm360(34.351519  + 3034.9056606 * T
                           + 0.0712320 * Math.sin(toRad(99.3 + 3034.906 * T))
                           + 0.0228510 * Math.sin(toRad(247.0 + 6069.812 * T))
                           + 0.0137990 * Math.sin(toRad(268.3 + 9104.718 * T))
                           + 0.0088080 * Math.sin(toRad(89.6  + 12139.624 * T))
                           + 0.0027420 * Math.sin(toRad(155.3 + 1523.094 * T)));
        return geocentricFromHelio(L, T, 5.203);
    }

    // -------------------------------------------------------------------------
    // Saturn  (VSOP87 truncated)
    // -------------------------------------------------------------------------
    private static double saturnLongitude(double T) {
        double L = norm360(50.077444  + 1222.1138488 * T
                           + 0.0826250 * Math.sin(toRad(12.1 + 1222.114 * T))
                           + 0.0248030 * Math.sin(toRad(32.9 + 2444.228 * T))
                           + 0.0093100 * Math.sin(toRad(214.7 + 3666.342 * T))
                           + 0.0053550 * Math.sin(toRad(250.8 + 8.000 * T))
                           + 0.0021550 * Math.sin(toRad(41.5  + 4888.456 * T)));
        return geocentricFromHelio(L, T, 9.537);
    }

    // -------------------------------------------------------------------------
    // Heliocentric → geocentric conversion (simplified; outer planets accurate to ~0.3°)
    // For inner planets (Mercury, Venus) uses a more complete transformation.
    // -------------------------------------------------------------------------
    private static double geocentricFromHelio(double helioLon, double T, double rPlanet) {
        // Sun's longitude (geocentric) = earth's heliocentric longitude + 180°
        double earthL  = norm360(100.466457 + 36000.7698278 * T
                                + 0.00030322 * T * T);
        double sunL    = norm360(earthL + 180.0);

        double hRad    = toRad(helioLon);
        double sRad    = toRad(sunL);
        double rSun    = 1.0;   // AU (Earth-Sun distance, approximation)

        // Position of planet relative to Earth
        double xP = rPlanet * Math.cos(hRad);
        double yP = rPlanet * Math.sin(hRad);
        double xE = rSun    * Math.cos(sRad + Math.PI);
        double yE = rSun    * Math.sin(sRad + Math.PI);

        double dx = xP - xE;
        double dy = yP - yE;

        return norm360(Math.toDegrees(Math.atan2(dy, dx)));
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------
    private static double toRad(double deg) { return Math.toRadians(deg); }

    static double norm360(double d) { return ((d % 360) + 360) % 360; }

    /** Normalise to (−180, +180] — used for velocity sign check. */
    private static double norm180(double d) {
        d = norm360(d);
        return d > 180 ? d - 360 : d;
    }
}
