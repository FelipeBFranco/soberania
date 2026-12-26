package io.github.felipebfranco.soberania.bridge.nations;

import java.util.List;

/** How a player's nation calls itself and whoever rules it. Words only: no government is stronger than another. */
public enum Government {
    KINGDOM("Reino", List.of("Rei", "Rainha")),
    EMPIRE("Império", List.of("Imperador", "Imperatriz")),
    THEOCRACY("Teocracia", List.of("Sumo Sacerdote", "Suma Sacerdotisa")),
    TECHNOCRACY("Tecnocracia", List.of("Grão-Engenheiro", "Grã-Engenheira"));

    public final String label;
    public final List<String> titles;

    Government(String label, List<String> titles) {
        this.label = label;
        this.titles = titles;
    }

    /** What the nation is while nobody has chosen. */
    public static Government of(String title) {
        for (Government government : values()) if (government.titles.contains(title)) return government;
        return KINGDOM;
    }
}
