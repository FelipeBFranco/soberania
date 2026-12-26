package io.github.felipebfranco.soberania.bridge.nations.core;

/** One kingdom, as numbers. {@code colony} is the MineColonies id for a player's, or 0 for the ones that live on their own. */
public final class Nation {
    public final int id;
    public final String culture;
    public final int colony;
    public String name;
    public String house;
    public String ruler;
    /** For a player's nation: the title its founder chose, or nothing. */
    public String title = "";
    public String coin = "";
    public String coins = "";
    /** What it sells and what it lacks: item ids. */
    public String makes = "";
    public String needs = "";
    public int color;
    public int x;
    public int z;
    public double aggression;
    public double commerce;
    public double honor;

    public double population;
    public double food;
    public double army;
    public double treasury;
    /** 0 to 100. At zero the house falls and another takes the throne. */
    public double stability;
    /** Regions held. All the land of the world is shared among the nations. */
    public int land;
    public int lastFall = -1000;

    public Nation(int id, String culture, int colony) {
        this.id = id;
        this.culture = culture;
        this.colony = colony;
    }

    public boolean isPlayer() {
        return colony != 0;
    }

    /** 1 camp, 2 hamlet, 3 town, 4 city, 5 kingdom. */
    public int stage() {
        double size = isPlayer() ? population * 10 : population;
        return size < 60 ? 1 : size < 180 ? 2 : size < 420 ? 3 : size < 800 ? 4 : 5;
    }

    public double strength() {
        return army * (0.6 + stability / 250);
    }

    /** How many of the capital's bronze coins one of its own is worth today. */
    public double coinValue() {
        double wealth = population <= 0 ? 0 : treasury / population;
        return Math.max(2, Math.min(12, 3 + stability / 25 + Math.min(5, wealth / 2)));
    }
}
