package io.github.felipebfranco.soberania.bridge.adaptability;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/** The numbers of what Adaptability takes from the dead. Nothing here knows the game. */
public final class AbsorbRules {
    /** Part of every attribute, before and after the skill is mastered. */
    public static final double PART = 0.75, PART_MASTERED = 1.25;
    /** Part of the list of abilities. */
    public static final double ABILITIES = 0.75, ABILITIES_MASTERED = 1;

    private AbsorbRules() {}

    public static double part(boolean mastered) {
        return mastered ? PART_MASTERED : PART;
    }

    /**
     * How much of a creature is still to be taken, when some of its kind was taken before: nothing the second time, and only the
     * difference once the skill is mastered. {@code worth} is how much this one counts: one born from a spawner is worth less.
     */
    public static double fresh(boolean mastered, double worth, double taken, boolean oncePerKind) {
        double part = part(mastered) * Math.clamp(worth, 0, 1);
        return oncePerKind ? Math.max(0, part - taken) : part;
    }

    /** How many of the creature's abilities the bearer may end up with. A list of one still gives that one. */
    public static int abilities(int listed, boolean mastered) {
        return (int) Math.ceil(listed * (mastered ? ABILITIES_MASTERED : ABILITIES) - 1e-9);
    }

    /** Picks at random among the abilities the bearer does not have, never going over the part of the whole list. */
    public static <T> List<T> pick(int listed, List<T> missing, boolean mastered, IntUnaryOperator random) {
        int room = abilities(listed, mastered) - (listed - missing.size());
        List<T> left = new ArrayList<>(missing);
        List<T> picked = new ArrayList<>();
        while (picked.size() < room && !left.isEmpty()) picked.add(left.remove(random.applyAsInt(left.size())));
        return picked;
    }

    /** The two sides of the energy, together never over the most one creature may give. */
    public static double energyScale(double aura, double magicules, double most) {
        double whole = aura + magicules;
        return whole <= most || whole <= 0 ? 1 : most / whole;
    }

    /** Lines like {@code minecraft:generic.max_health=2000}. What cannot be read is no limit at all. */
    public static double limit(List<? extends String> lines, String attribute) {
        for (String line : lines) {
            int equals = line.indexOf('=');
            if (equals < 0 || !line.substring(0, equals).trim().equals(attribute)) continue;
            try {
                return Math.max(0, Double.parseDouble(line.substring(equals + 1).trim()));
            } catch (NumberFormatException e) {
                return Double.POSITIVE_INFINITY;
            }
        }
        return Double.POSITIVE_INFINITY;
    }

    /** Whoever absorbed goes past the cut every creature has. The end is a million, the most the pack lets an attribute hold. */
    public static double past(double value, double cut) {
        return Math.max(cut, Math.min(value, 1_000_000));
    }

    /** For the measure: what the whole world would give. */
    static void add(Map<String, Double> sums, String attribute, double amount) {
        sums.merge(attribute, amount, Double::sum);
    }
}
