package io.github.felipebfranco.soberania.bridge.nations.core;

import java.util.Set;

/** Portuguese gives titles and houses an article. The first word of the name decides which. */
public final class Words {
    private static final Set<String> FEMININE = Set.of("Rainha", "Capitã", "Arquimaga", "Senhora", "Dogaresa", "Imperatriz", "Suma", "Grã-Engenheira", "Casa", "Torre");
    private static final Set<String> MASCULINE = Set.of("Rei", "Capitão", "Arquimago", "Senhor", "Doge", "Imperador", "Sumo", "Grão-Engenheiro", "Clã");

    private Words() {}

    /** "da Arquimaga", "do Clã", "de Fulano". */
    public static String of(String name) {
        return (isFeminine(name) ? "da " : isMasculine(name) ? "do " : "de ") + name;
    }

    /** "à Arquimaga", "ao Clã", "a Fulano". */
    public static String to(String name) {
        return (isFeminine(name) ? "à " : isMasculine(name) ? "ao " : "a ") + name;
    }

    /** "A Torre", "O Clã". */
    public static String the(String name) {
        return (isFeminine(name) ? "A " : isMasculine(name) ? "O " : "") + name;
    }

    private static boolean isFeminine(String name) {
        return FEMININE.contains(first(name));
    }

    private static boolean isMasculine(String name) {
        return MASCULINE.contains(first(name));
    }

    private static String first(String name) {
        int space = name.indexOf(' ');
        return space < 0 ? name : name.substring(0, space);
    }
}
