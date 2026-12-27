package io.github.felipebfranco.soberania.bridge.tiers;

/** The sums behind the powers of the tools, without the game. */
final class ToolRules {
    /** Ticks a hot engine takes to go out, once it starts cooling. */
    static final int COOLING = 40;

    private ToolRules() {}

    /** How hot an engine is, from 0 to 1. Only one block per tick counts: breaking many at once does not heat it at once. */
    static final class Heat {
        private float level;
        private long lastBlock = Long.MIN_VALUE, lastUse;

        float level() {
            return level;
        }

        /** Whether it got hotter. */
        boolean broke(long now, int blocks) {
            lastUse = now;
            if (now == lastBlock || level >= 1) return false;
            lastBlock = now;
            level = Math.min(1, level + 1F / blocks);
            return true;
        }

        /** Digging a hard block keeps it hot, though it does not heat it. */
        void digs(long now) {
            lastUse = now;
        }

        /** Called every {@code step} ticks. Whether it got colder. */
        boolean rests(long now, double seconds, int step) {
            if (now - lastUse <= seconds * 20) return false;
            level = Math.max(0, level - (float) step / COOLING);
            return true;
        }
    }

    /** Counts the blows that hurt. All that one swing hits, in the same tick, is one blow. */
    static final class Blows {
        private int landed;
        private long tick = Long.MIN_VALUE;
        private boolean special, counted;

        /** Whether the blow given now is the special one. */
        boolean isSpecial(long now, int every) {
            if (now != tick) {
                tick = now;
                counted = false;
                special = landed >= every - 1;
            }
            return special;
        }

        /** Once the blow of {@link #isSpecial} has hurt somebody. Whether it is the first one it hurt. */
        boolean hurt() {
            if (counted) return false;
            counted = true;
            landed = special ? 0 : landed + 1;
            return true;
        }
    }

    /** What is left to push somebody who resists it. */
    static double shove(double strength, double resistance) {
        return strength * Math.max(0, 1 - resistance);
    }
}
