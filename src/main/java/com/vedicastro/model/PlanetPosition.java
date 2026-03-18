package com.vedicastro.model;

/**
 * A graha's position in the natal chart.
 *
 * @param planet          The graha.
 * @param tropicalLon     Tropical (Western) ecliptic longitude, degrees.
 * @param siderealLon     Sidereal longitude after Lahiri ayanamsa, degrees.
 * @param rashi           Vedic sign the planet occupies.
 * @param degreesInSign   Degrees within the sign (0–29.999…).
 * @param house           Bhava (house) number 1–12 (Whole Sign).
 * @param isRetrograde    True if the planet is in retrograde motion.
 */
public record PlanetPosition(
    Planet  planet,
    double  tropicalLon,
    double  siderealLon,
    Rashi   rashi,
    double  degreesInSign,
    int     house,
    boolean isRetrograde
) {
    /** Formatted degrees°minutes' string for display. */
    public String formattedDegrees() {
        int deg = (int) degreesInSign;
        int min = (int)((degreesInSign - deg) * 60);
        return "%d° %02d'%s".formatted(deg, min, isRetrograde ? " ℞" : "");
    }

    /** Short label for chart cells: e.g. "Su 12°34'" */
    public String chartLabel() {
        return planet.abbr + " " + formattedDegrees();
    }
}
