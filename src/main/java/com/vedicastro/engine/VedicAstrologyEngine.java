package com.vedicastro.engine;

import com.vedicastro.model.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Concrete implementation of the astrology calculation pipeline:
 *   1. Compute tropical planetary longitudes (EphemerisCalculator)
 *   2. Apply Lahiri ayanamsa → sidereal longitudes
 *   3. Compute Lagna (HouseCalculator)
 *   4. Assign rashis and Whole-Sign houses to each planet
 *   5. Wrap everything in a NatalChart
 */
public class VedicAstrologyEngine implements AstrologyEngine {

    @Override
    public Chart calculate(BirthData birthData) {
        // Legacy Chart record — delegate to the richer NatalChart
        NatalChart nc = calculateNatal(birthData);
        double[] planetLons = nc.getPlanets().stream()
            .mapToDouble(PlanetPosition::siderealLon)
            .toArray();
        return new Chart(birthData, planetLons, nc.getHouseCusps(), nc.getAyanamsa());
    }

    /**
     * Full natal chart calculation — the primary API.
     */
    public NatalChart calculateNatal(BirthData birthData) {
        double jde       = birthData.julianDay();
        double ayanamsa  = LahiriAyanamsa.forJulianDay(jde);

        // Tropical longitudes for all 9 planets
        double[] tropLon = EphemerisCalculator.compute(jde);
        boolean[] retro  = EphemerisCalculator.retrogradeFlags(jde);

        // Tropical → sidereal
        double[] sidLon  = new double[9];
        for (int i = 0; i < 9; i++) {
            sidLon[i] = LahiriAyanamsa.toSidereal(tropLon[i], jde);
        }

        // Lagna
        double tropAsc  = HouseCalculator.ascendant(jde, birthData.latitude(), birthData.longitude());
        double sidAsc   = LahiriAyanamsa.toSidereal(tropAsc, jde);
        Rashi  lagna    = Rashi.fromLongitude(sidAsc);
        int    lagnaNum = lagna.number;

        // House cusps (Whole Sign)
        double[] cusps = HouseCalculator.wholeSignCusps(sidAsc);

        // Build PlanetPosition list
        Planet[] planetEnum = Planet.values();
        List<PlanetPosition> positions = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            Rashi  rashi    = Rashi.fromLongitude(sidLon[i]);
            double degInSign = Rashi.degreesInSign(sidLon[i]);
            int    house    = HouseCalculator.wholeSignHouse(sidLon[i], lagnaNum);
            positions.add(new PlanetPosition(
                planetEnum[i], tropLon[i], sidLon[i], rashi, degInSign, house, retro[i]
            ));
        }

        return new NatalChart(birthData, positions, lagna, sidAsc, cusps, ayanamsa);
    }
}
