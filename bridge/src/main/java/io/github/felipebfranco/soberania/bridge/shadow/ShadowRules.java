package io.github.felipebfranco.soberania.bridge.shadow;

/** The numbers of the shadow legion, without anything of the game: what a summon costs, how long a shadow rests, how the bearer's pain is shared. */
public final class ShadowRules {
    public static final int TICKS = 20;
    /** Most slots anyone can have. */
    public static final int MAX_SLOTS = 10;
    static final int SLOTS = 5, SLOTS_MASTERED = 7;
    static final float SHARED = 0.5F;
    static final float MASTERY_BONUS = 0.5F;

    private static final double COST_BASE = 20, COST_PER_EP = 0.04, COST_PER_LIFE = 0.5;
    /** Up to this much life a shadow rests the least; past the next one the time grows slower and slower. */
    private static final double SMALL = 20, STRONG = 100;
    private static final double REST_MIN = 60, REST_STRONG = 120, REST_STEP = 60, REST_MAX = 600;
    private static final double LOCK_MIN = 3600, LOCK_STEP = 1800, LOCK_MAX = 3 * 3600;
    /** A shadow at rest gets this part of its life back every second. */
    static final float RECOVERY = 0.01F;
    private static final double BLOW_MIN = 1, BLOW_PER_LIFE = 0.1, BLOW_MAX = 20;

    private ShadowRules() {}

    /** Awakened means a true demon lord or a true hero. */
    public static int slots(boolean mastered, boolean awakened) {
        return awakened ? MAX_SLOTS : mastered ? SLOTS_MASTERED : SLOTS;
    }

    /** How much stronger than in life. */
    public static float strength(double mastery, double maxMastery) {
        if (maxMastery <= 0) return 1;
        return 1 + MASTERY_BONUS * (float) clamp(mastery / maxMastery, 0, 1);
    }

    /** Magicules to bring one shadow out. */
    public static double cost(double ep, double maxLife, double multiplier) {
        return Math.ceil((COST_BASE + COST_PER_EP * Math.max(0, ep) + COST_PER_LIFE * Math.max(0, maxLife)) * Math.max(0, multiplier));
    }

    /** Ticks of rest after dying in a fight. */
    public static int restTicks(double maxLife, double multiplier) {
        double seconds = maxLife <= STRONG
            ? REST_MIN + (REST_STRONG - REST_MIN) * clamp((maxLife - SMALL) / (STRONG - SMALL), 0, 1)
            : Math.min(REST_MAX, REST_STRONG + REST_STEP * log2(maxLife / STRONG));
        return ticks(seconds, multiplier);
    }

    /** Ticks a shadow and its slot stay locked after dying in the bearer's place: an hour at least, whatever the multiplier. */
    public static int lockTicks(double maxLife, double multiplier) {
        double seconds = maxLife <= STRONG ? LOCK_MIN : Math.min(LOCK_MAX, LOCK_MIN + LOCK_STEP * log2(maxLife / STRONG));
        return Math.max(ticks(LOCK_MIN, 1), ticks(seconds, multiplier));
    }

    /** The hit of a creature that never had one of its own. */
    public static double simpleBlow(double maxLife) {
        return clamp(maxLife * BLOW_PER_LIFE, BLOW_MIN, BLOW_MAX);
    }

    /**
     * Shares half of the damage among the shadows in equal parts. One with less life than its part gives all it has, and the others take
     * what is missing.
     *
     * @param lives the life of each shadow; zero or less takes nothing
     * @return what each one loses
     */
    public static float[] share(float damage, float[] lives) {
        float[] taken = new float[lives.length];
        float left = Math.max(0, damage) * SHARED;
        int standing = 0;
        for (float life : lives) if (life > 0) standing++;
        while (standing > 0 && left > 1.0E-4F) {
            float part = left / standing;
            standing = 0;
            for (int i = 0; i < lives.length; i++) {
                float room = lives[i] - taken[i];
                if (room <= 0) continue;
                float bite = Math.min(room, part);
                // Lands exactly on the life it had, so that a dead shadow is really dead.
                taken[i] = bite == room ? lives[i] : taken[i] + bite;
                left -= bite;
                if (taken[i] < lives[i]) standing++;
            }
        }
        return taken;
    }

    /** What the bearer still feels after the shadows took their parts. */
    public static float felt(float damage, float[] taken) {
        float total = 0;
        for (float part : taken) total += part;
        return Math.max(0, damage - total);
    }

    /** Why a creature cannot be put in a slot, or null when it can. Bosses and types go by slot; the one being changed is ignored. */
    public static Refusal refuse(int slot, int open, boolean slotLocked, boolean slotResting, boolean slotOut, boolean creatureLocked,
                                 boolean creatureIsBoss, boolean[] bosses) {
        if (slot < 0 || slot >= open) return Refusal.CLOSED;
        if (slotLocked) return Refusal.SLOT_LOCKED;
        if (slotResting) return Refusal.SLOT_RESTING;
        if (slotOut) return Refusal.OUT;
        if (creatureLocked) return Refusal.CREATURE_LOCKED;
        if (creatureIsBoss) {
            for (int i = 0; i < bosses.length; i++) if (i != slot && bosses[i]) return Refusal.SECOND_BOSS;
        }
        return null;
    }

    public enum Refusal { CLOSED, SLOT_LOCKED, SLOT_RESTING, OUT, CREATURE_LOCKED, SECOND_BOSS }

    /** Time left, as short as it can be read: {@code 45 s}, {@code 12 min}, {@code 1 h 05}. */
    public static String clock(int ticks) {
        int seconds = (Math.max(0, ticks) + TICKS - 1) / TICKS;
        if (seconds < 60) return seconds + " s";
        int minutes = (seconds + 59) / 60;
        if (minutes < 60) return minutes + " min";
        return minutes / 60 + " h" + (minutes % 60 == 0 ? "" : String.format(" %02d", minutes % 60));
    }

    private static int ticks(double seconds, double multiplier) {
        return (int) Math.round(seconds * Math.max(0, multiplier) * TICKS);
    }

    private static double log2(double value) {
        return Math.log(value) / Math.log(2);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
