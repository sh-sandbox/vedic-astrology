package com.vedicastro.engine;

import com.vedicastro.model.Planet;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Vimshottari Dasha calculator — the primary dasha system in Parashari Vedic astrology.
 *
 * The 120-year cycle is divided among the 9 planets based on the Moon's nakshatra at birth.
 * The cycle order and durations (in years):
 *   Ketu 7 · Venus 20 · Sun 6 · Moon 10 · Mars 7 · Rahu 18 · Jupiter 16 · Saturn 19 · Mercury 17
 */
public final class DashaCalculator {

    /** Dasha years for each planet (indexed by ordinal of DASHA_ORDER). */
    private static final Planet[] DASHA_ORDER = {
        Planet.KETU, Planet.VENUS, Planet.SUN, Planet.MOON,
        Planet.MARS, Planet.RAHU, Planet.JUPITER, Planet.SATURN, Planet.MERCURY
    };

    private static final int[] DASHA_YEARS = { 7, 20, 6, 10, 7, 18, 16, 19, 17 };
    private static final int TOTAL_YEARS   = 120;

    // 27 Nakshatras mapped to their dasha lord (0 = Ketu, repeats every 9)
    private static final int[] NAKSHATRA_LORD_IDX = {
        0, 1, 2, 3, 4, 5, 6, 7, 8,   // Ashwini–Ashlesha
        0, 1, 2, 3, 4, 5, 6, 7, 8,   // Magha–Jyeshtha
        0, 1, 2, 3, 4, 5, 6, 7, 8    // Mula–Revati
    };

    /** A single dasha or antardasha period. */
    public record DashaPeriod(
        Planet lord,
        Planet sublord,     // null for main dasha
        LocalDate start,
        LocalDate end,
        boolean isCurrent
    ) {
        public String label() {
            return sublord == null
                ? lord.fullName + " Dasha"
                : lord.fullName + "/" + sublord.fullName;
        }
    }

    private DashaCalculator() {}

    /**
     * Computes the Vimshottari dasha sequence starting from birth.
     *
     * @param moonSiderealLon  Sidereal longitude of the Moon (degrees)
     * @param birthDate        Native's birth date
     * @param birthJde         Julian day of birth
     * @return List of main-dasha periods for the full 120-year cycle
     */
    public static List<DashaPeriod> computeDashas(double moonSiderealLon,
                                                   LocalDate birthDate,
                                                   double birthJde) {
        // Identify birth nakshatra (0–26)
        double normLon  = ((moonSiderealLon % 360) + 360) % 360;
        int nakshatra   = (int)(normLon / (360.0 / 27.0));  // 0-indexed
        double degInNak = normLon % (360.0 / 27.0);
        double nakSize  = 360.0 / 27.0;  // 13.3333...°

        int lordIdx = NAKSHATRA_LORD_IDX[nakshatra];

        // Fraction of the first dasha already elapsed at birth
        double elapsed = degInNak / nakSize;
        double remainingYears = DASHA_YEARS[lordIdx] * (1.0 - elapsed);

        List<DashaPeriod> result = new ArrayList<>();
        LocalDate today   = LocalDate.now();
        LocalDate current = birthDate;

        for (int i = 0; i < 9; i++) {
            int idx = (lordIdx + i) % 9;
            double years = (i == 0) ? remainingYears : DASHA_YEARS[idx];
            long days    = Math.round(years * 365.25);
            LocalDate end = current.plusDays(days);

            boolean isCurrent = !today.isBefore(current) && today.isBefore(end);

            result.add(new DashaPeriod(
                DASHA_ORDER[idx], null, current, end, isCurrent
            ));
            current = end;
        }
        return result;
    }

    /**
     * Computes antardasha (sub-periods) within a given main dasha.
     *
     * @param mainDasha  The parent dasha period
     * @param lordIdx    Index of the main dasha lord in DASHA_ORDER
     */
    public static List<DashaPeriod> computeAntardashas(DashaPeriod mainDasha, int lordIdx) {
        long totalDays = ChronoUnit.DAYS.between(mainDasha.start(), mainDasha.end());
        LocalDate today   = LocalDate.now();
        LocalDate current = mainDasha.start();
        List<DashaPeriod> result = new ArrayList<>();

        for (int i = 0; i < 9; i++) {
            int subIdx = (lordIdx + i) % 9;
            // Antardasha proportion = (mainDasha years × subDasha years) / 120
            double subYears = (double) DASHA_YEARS[lordIdx] * DASHA_YEARS[subIdx] / TOTAL_YEARS;
            long days = Math.round(subYears * 365.25);
            LocalDate end = current.plusDays(days);

            boolean isCurrent = !today.isBefore(current) && today.isBefore(end);
            result.add(new DashaPeriod(
                DASHA_ORDER[lordIdx], DASHA_ORDER[subIdx], current, end, isCurrent
            ));
            current = end;
        }
        return result;
    }

    /**
     * Returns the index of a planet lord in DASHA_ORDER.
     */
    public static int lordIndex(Planet planet) {
        for (int i = 0; i < DASHA_ORDER.length; i++) {
            if (DASHA_ORDER[i] == planet) return i;
        }
        return -1;
    }

    public static Planet[] getDashaOrder() { return DASHA_ORDER.clone(); }
    public static int[] getDashaYears()    { return DASHA_YEARS.clone(); }
}
