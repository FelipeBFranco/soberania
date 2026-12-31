package io.github.felipebfranco.soberania.bridge.adaptability;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/** The numbers of what Adaptability takes from the dead. Nothing here knows the game. */
public final class AbsorbRules {
    /** A mastered skill takes this many times more, and holds a quarter more: a boss goes from 75% to 125%. */
    public static final double MASTERED = 5 / 3D, ROOM_MASTERED = 1.25;
    /** Part of the list of abilities. */
    public static final double ABILITIES = 0.75, ABILITIES_MASTERED = 1;

    public enum Weight {
        COMMON("comum"), STRONG("forte"), BOSS("chefe");

        final String title;

        Weight(String title) {
            this.title = title;
        }
    }

    /** What a body with this much energy of its own can hold of what was absorbed. The rest is kept, and waits for it to evolve. */
    public record Room(double energy, double life, double attack, double armor, double toughness, double spirit) {}

    private AbsorbRules() {}

    /** Whether a creature with a boss bar is also big enough to be one. */
    public static boolean earnsBossBar(double energy, double life) {
        return energy >= 4000 || life >= 100;
    }

    public static double part(double part, boolean mastered) {
        return mastered ? part * MASTERED : part;
    }

    /** Lines like {@code 100000 150 15 10 5 750}, from the weakest body to the strongest. What cannot be read is skipped. */
    public static List<Room> rooms(List<? extends String> lines) {
        List<Room> rooms = new ArrayList<>();
        for (String line : lines) {
            String[] words = line.trim().split("\\s+");
            if (words.length != 6) continue;
            try {
                double[] n = new double[6];
                for (int i = 0; i < 6; i++) n[i] = Math.max(0, Double.parseDouble(words[i]));
                rooms.add(new Room(n[0], n[1], n[2], n[3], n[4], n[5]));
            } catch (NumberFormatException e) {
                // Someone wrote a word where a number goes: the other lines still count.
            }
        }
        rooms.sort(Comparator.comparingDouble(Room::energy));
        return rooms;
    }

    /** The last one this energy reaches; the first for whoever reaches none. Null if there are no rooms, and so no limit. */
    @Nullable
    public static Room room(List<Room> rooms, double energy) {
        Room found = rooms.isEmpty() ? null : rooms.getFirst();
        for (Room room : rooms) if (energy >= room.energy()) found = room;
        return found;
    }

    /** The one after it, or null for whoever is at the top. */
    @Nullable
    public static Room next(List<Room> rooms, double energy) {
        for (Room room : rooms) if (energy < room.energy() && room != rooms.getFirst()) return room;
        return null;
    }

    /**
     * How much of a creature is still to be taken, when some of its kind was taken before: nothing the second time, and only the
     * difference once the skill is mastered. {@code worth} is how much this one counts: one born from a spawner is worth less.
     */
    public static double fresh(double part, double worth, double taken, boolean oncePerKind) {
        double whole = part * Math.clamp(worth, 0, 1);
        return oncePerKind ? Math.max(0, whole - taken) : whole;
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

    /** For the measure: what the whole world would give. */
    static void add(Map<String, Double> sums, String attribute, double amount) {
        sums.merge(attribute, amount, Double::sum);
    }
}
