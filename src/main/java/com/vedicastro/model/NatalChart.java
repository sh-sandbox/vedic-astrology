package com.vedicastro.model;

import java.util.List;
import java.util.UUID;

/** Complete Vedic natal chart — the central domain object. */
public class NatalChart {

    private final String id;
    private final BirthData birthData;
    private final List<PlanetPosition> planets;
    private final Rashi lagna;          // Ascendant sign
    private final double lagnaLon;      // Sidereal longitude of exact ascendant
    private final double[] houseCusps;  // 12 Whole Sign cusps (sidereal), index 0 = house 1
    private final double ayanamsa;
    private final long calculatedAt;    // epoch millis

    public NatalChart(BirthData birthData,
                      List<PlanetPosition> planets,
                      Rashi lagna,
                      double lagnaLon,
                      double[] houseCusps,
                      double ayanamsa) {
        this.id           = UUID.randomUUID().toString();
        this.birthData    = birthData;
        this.planets      = List.copyOf(planets);
        this.lagna        = lagna;
        this.lagnaLon     = lagnaLon;
        this.houseCusps   = houseCusps.clone();
        this.ayanamsa     = ayanamsa;
        this.calculatedAt = System.currentTimeMillis();
    }

    // ---- accessors ----

    public String getId()                    { return id; }
    public BirthData getBirthData()          { return birthData; }
    public List<PlanetPosition> getPlanets() { return planets; }
    public Rashi getLagna()                  { return lagna; }
    public double getLagnaLon()              { return lagnaLon; }
    public double[] getHouseCusps()          { return houseCusps.clone(); }
    public double getAyanamsa()              { return ayanamsa; }
    public long getCalculatedAt()            { return calculatedAt; }

    /** Returns all planets in the given house (1-12). */
    public List<PlanetPosition> planetsInHouse(int house) {
        return planets.stream().filter(p -> p.house() == house).toList();
    }

    /** Returns the position for a specific planet, or null if not present. */
    public PlanetPosition getPosition(Planet planet) {
        return planets.stream().filter(p -> p.planet() == planet).findFirst().orElse(null);
    }

    /** Formatted ayanamsa string, e.g. "23° 51' 22\"" */
    public String formattedAyanamsa() {
        int deg = (int) ayanamsa;
        int min = (int)((ayanamsa - deg) * 60);
        int sec = (int)(((ayanamsa - deg) * 60 - min) * 60);
        return "%d° %02d' %02d\"".formatted(deg, min, sec);
    }
}
