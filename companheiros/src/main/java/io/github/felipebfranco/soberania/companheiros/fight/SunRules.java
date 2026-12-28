package io.github.felipebfranco.soberania.companheiros.fight;

/** The arithmetic of the fight and of the spawns, without the game, so that it can be tested on its own. */
public final class SunRules {
    public static final int PHASES = 4;

    private SunRules() {}

    /** Life for this many players: the base, plus a share of it for each one after the first, up to a limit. */
    public static double life(double base, double sharePerExtra, int players, int mostPlayers) {
        int extra = Math.max(0, Math.min(players, mostPlayers) - 1);
        return base * (1 + sharePerExtra * extra);
    }

    /** Fraction of the life at which a phase begins: 1, 0.75, 0.5 and 0.25. */
    public static float ceiling(int phase) {
        return 1 - (phase - 1F) / PHASES;
    }

    /** Fraction of the life at which a phase ends. No single blow takes the life below it, so no phase is skipped. */
    public static float floor(int phase) {
        return 1 - (float) phase / PHASES;
    }

    /** The life at which a phase ends. The last one ends at 1 and not at 0, because the life is never written below 1. */
    public static float end(int phase, float most) {
        return Math.max(1, floor(phase) * most);
    }

    public static int phaseAt(float fraction) {
        for (int phase = PHASES; phase > 1; phase--) if (fraction <= ceiling(phase)) return phase;
        return 1;
    }

    // ---- how hard it is. Difficulty 1 is the one of the tables; it multiplies the life and every blow and shortens every pause.

    /** Nothing hits before this many ticks of warning, whatever the difficulty: 0.6 s. */
    public static final int LEAST_WARNING = 12;
    /** From the warning of a sword to its fall. */
    public static final int SWORD = 28, SWORD_LEAST = 16;
    /** From the last warning of the shield to its burst. */
    public static final int BURST = 44;
    /** Each player has a blue circle this near: about two seconds of running, and the sun takes three. */
    public static final double SHELTER_REACH = 12;
    /** Ticks that the heat of the end takes to come back, and to begin after the message. */
    public static final int HEAT_EVERY = 40, HEAT_WARNING = 200;
    private static final double[] HASTE = {1, 1.15, 1.3, 1.5};
    private static final int[] REST = {26, 20, 15, 10};

    /** Each phase warns for less time, but never for less than what it takes to walk away. */
    public static int warning(int ticks, int least, int phase, double difficulty) {
        double hurry = Math.sqrt(difficulty);
        return (int) Math.max(LEAST_WARNING, Math.max(Math.round(ticks / HASTE[phase - 1] / hurry), Math.round(least / Math.max(1, hurry))));
    }

    /** Ticks between two moves. Once the arena burns it hardly rests. */
    public static int rest(int phase, double difficulty, boolean burning) {
        return (int) Math.max(5, Math.round((burning ? Math.min(REST[phase - 1], 6) : REST[phase - 1]) / difficulty));
    }

    /** Moves that may come one right after the other, without a rest between them. */
    public static int chain(int phase) {
        return phase == 1 ? 0 : phase == PHASES ? 2 : 1;
    }

    /** Chance of each of them. */
    public static double chainChance(int phase) {
        return 0.15 * phase;
    }

    /** Charges in a row. roll goes from 0 to 1. */
    public static int charges(int phase, double roll) {
        return phase < 3 ? 1 : phase == 3 && roll < 0.6 ? 2 : 3;
    }

    /** Blocks a charge covers in a tick. */
    public static double chargeSpeed(int phase) {
        return 1.3 + 0.12 * Math.max(0, phase - 2);
    }

    /** Ticks until the next sun, after so many of them. */
    public static int untilSun(int suns, int firstSeconds, int leastSeconds, double difficulty) {
        return (int) Math.round(20 * Math.max(leastSeconds, firstSeconds - 4.0 * suns) / Math.max(1, difficulty));
    }

    /** Radius of the blue circles of each sun, counted from zero. */
    public static double shelter(int suns) {
        return Math.max(2, 3 - 0.35 * suns);
    }

    /** Blocks a tick at which they slide: the first ones stand still. */
    public static double shelterSpeed(int suns) {
        return Math.min(0.08, 0.03 * suns);
    }

    /** Share of the life that each wave of heat takes, this many ticks after it began: it grows by as much again every minute. */
    public static double heat(double share, int ticks, double difficulty) {
        return ticks < 0 ? 0 : share * difficulty * (1 + ticks / 1200);
    }

    /**
     * A blow has a common part, which armor lowers like any other, and a part that is a share of the victim's life, which it does not.
     * arrived is what is left after armor, enchantments and effects, which took lowered away; what skills took before them stays taken.
     */
    public static double landed(double arrived, double lowered, double common, double share) {
        double whole = common + share;
        return whole <= 0 ? arrived : (arrived * common + (arrived + lowered) * share) / whole;
    }

    /** Orbs that carry the experience of one victory, one every {@link #ORB_EVERY} ticks: about ten seconds, like the dragon's. */
    public static final int ORBS = 40, ORB_EVERY = 5;

    /** Value of each orb; the last one takes what is left. */
    public static int orb(int total) {
        return Math.max(1, (total + ORBS - 1) / ORBS);
    }

    /**
     * On average, one group in this many chunks of the biome when the land is generated. The game tries 0.1 / (1 - 0.1) groups of
     * animals per chunk and draws the species by weight; then only one in oneIn chunks takes ours.
     */
    public static double chunksPerGroup(double weight, double weightOfAll, int oneIn) {
        return oneIn * weightOfAll / weight * 9;
    }
}
