package com.vedicastro.engine;

import com.vedicastro.model.BirthData;

/**
 * Central engine interface for all Vedic astronomical calculations.
 *
 * Implementations will compute planetary positions, house cusps, dashas,
 * yogas, etc. The foundation is intentionally thin — concrete logic
 * will be added as each feature is built.
 */
public interface AstrologyEngine {

    /**
     * Compute a full natal chart from birth data.
     * Returns a {@link Chart} containing planetary positions and house cusps.
     */
    Chart calculate(BirthData birthData);

    // -------------------------------------------------------------------------
    // Placeholder result type — fields will expand per feature
    // -------------------------------------------------------------------------
    record Chart(
        BirthData birthData,
        double[] planetaryLongitudes,  // 0=Sun … 8=Ketu, tropical ecliptic degrees
        double[] houseCusps,           // 12 house cusps in sidereal degrees
        double ayanamsa                // Lahiri ayanamsa at birth moment
    ) {}
}
