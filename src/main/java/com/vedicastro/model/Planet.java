package com.vedicastro.model;

/** The 9 Vedic grahas (planets). */
public enum Planet {
    SUN     ("Sun",     "Su", "☉"),
    MOON    ("Moon",    "Mo", "☽"),
    MARS    ("Mars",    "Ma", "♂"),
    MERCURY ("Mercury", "Me", "☿"),
    JUPITER ("Jupiter", "Ju", "♃"),
    VENUS   ("Venus",   "Ve", "♀"),
    SATURN  ("Saturn",  "Sa", "♄"),
    RAHU    ("Rahu",    "Ra", "☊"),
    KETU    ("Ketu",    "Ke", "☋");

    public final String fullName;
    public final String abbr;
    public final String symbol;

    Planet(String fullName, String abbr, String symbol) {
        this.fullName = fullName;
        this.abbr     = abbr;
        this.symbol   = symbol;
    }
}
