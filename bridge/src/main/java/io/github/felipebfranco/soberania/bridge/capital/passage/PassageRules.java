package io.github.felipebfranco.soberania.bridge.capital.passage;

/** How long each part of the passage to the capital takes, and what breaks it. Nothing of the game in here. */
public final class PassageRules {
    public static final int SECOND = 20;
    /** The last part of the wait, in which the body comes apart, and what it takes to be put back together on the other side. */
    public static final int DISSOLVES = 40, REBUILDS = 40;
    /** What a broken circle takes to give the body back. */
    public static final int GIVES_BACK = 6;

    private PassageRules() {}

    /** Counted from the end, so that the last count is always "1". */
    static boolean isCount(int age, int lasts) {
        return age < lasts && (lasts - age) % SECOND == 0;
    }

    static int secondsLeft(int age, int lasts) {
        return Math.ceilDiv(Math.max(0, lasts - age), SECOND);
    }

    static boolean startsDissolving(int age, int lasts) {
        return age == lasts - DISSOLVES;
    }

    static boolean arrives(int age, int lasts) {
        return age >= lasts;
    }

    /**
     * Whether some life was lost since the last look. Taking off an armor that gave life lowers it too, and nobody was hurt: then it is
     * exactly as much as now fits.
     */
    static boolean isHurt(double before, double mostBefore, double now, double mostNow) {
        double hair = 1.0E-3;
        return now < before - hair && !(mostNow < mostBefore && now >= mostNow - hair);
    }

    /** How much of a body is gone, from 0 to 1, after so long coming apart. It starts after a flash and is over just before the passage. */
    public static float gone(float age) {
        return Math.clamp((age - 4) / (DISSOLVES - 6), 0, 1);
    }

    /** How much of it is back on the other side. */
    public static float back(float age) {
        return Math.clamp((age - 4) / (REBUILDS - 6), 0, 1);
    }

    /** What is still missing of a body whose circle broke. */
    public static float givenBack(float goneThen, float age) {
        return goneThen * Math.clamp(1 - age / GIVES_BACK, 0, 1);
    }
}
