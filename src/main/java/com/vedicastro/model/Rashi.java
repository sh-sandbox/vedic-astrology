package com.vedicastro.model;

/** The 12 Vedic rashis (zodiac signs), 1-indexed to match traditional numbering. */
public enum Rashi {
    MESHA     (1,  "Mesha",      "Aries",       "Ar", "♈"),
    VRISHABHA (2,  "Vrishabha",  "Taurus",       "Ta", "♉"),
    MITHUNA   (3,  "Mithuna",    "Gemini",       "Ge", "♊"),
    KARKATA   (4,  "Karkata",    "Cancer",       "Cn", "♋"),
    SIMHA     (5,  "Simha",      "Leo",          "Le", "♌"),
    KANYA     (6,  "Kanya",      "Virgo",        "Vi", "♍"),
    TULA      (7,  "Tula",       "Libra",        "Li", "♎"),
    VRISCHIKA (8,  "Vrischika",  "Scorpio",      "Sc", "♏"),
    DHANU     (9,  "Dhanu",      "Sagittarius",  "Sg", "♐"),
    MAKARA    (10, "Makara",     "Capricorn",    "Cp", "♑"),
    KUMBHA    (11, "Kumbha",     "Aquarius",     "Aq", "♒"),
    MEENA     (12, "Meena",      "Pisces",       "Pi", "♓");

    /** Traditional 1-based index (Aries = 1). */
    public final int number;
    public final String sanskrit;
    public final String english;
    public final String abbr;
    public final String symbol;

    Rashi(int number, String sanskrit, String english, String abbr, String symbol) {
        this.number   = number;
        this.sanskrit = sanskrit;
        this.english  = english;
        this.abbr     = abbr;
        this.symbol   = symbol;
    }

    /** Returns the Rashi for a sidereal ecliptic longitude (0–360°). */
    public static Rashi fromLongitude(double siderealLongitude) {
        double lon = ((siderealLongitude % 360) + 360) % 360;
        int idx = (int)(lon / 30.0);
        return values()[idx];
    }

    /** Returns the Rashi for a 1-based sign number. */
    public static Rashi fromNumber(int number) {
        return values()[(number - 1 + 12) % 12];
    }

    /** Degrees within this sign (0–29.999…). */
    public static double degreesInSign(double siderealLongitude) {
        double lon = ((siderealLongitude % 360) + 360) % 360;
        return lon % 30.0;
    }
}
