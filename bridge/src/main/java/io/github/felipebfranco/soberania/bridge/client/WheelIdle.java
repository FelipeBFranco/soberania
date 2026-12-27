package io.github.felipebfranco.soberania.bridge.client;

/**
 * The emperor's wheel, alive but in no hurry: it never stops turning, and now and then the mechanism takes half a spoke by itself, with a
 * faint glow and no sound. Everything repeats after {@link #ROUND}, one full turn, so the count of ticks may grow forever without losing
 * precision. Times are in ticks, with fractions; angles in degrees.
 */
final class WheelIdle {
    /** 50 seconds. */
    static final int ROUND = 1000;
    static final float HALF_SPOKE = WheelSpin.SPOKE / 2;

    /** When it steps. Not evenly, or it would sound like a clock to the eye. */
    private static final int[] STEPS = {290, 760};
    private static final float STEP = 16;
    private static final float GLOW_FADE = 50;
    private static final float GLOW = 0.35F;
    private static final float SLOW = (360 - HALF_SPOKE * STEPS.length) / ROUND;

    private WheelIdle() {}

    private static float time(int ticks, float partialTick) {
        return Math.floorMod(ticks, ROUND) + partialTick;
    }

    static float angle(int ticks, float partialTick) {
        float time = time(ticks, partialTick);
        float angle = SLOW * time;
        for (int step : STEPS) {
            float done = Math.clamp((time - step) / STEP, 0, 1);
            // Starts and ends without a jerk.
            angle += HALF_SPOKE * done * done * (3 - 2 * done);
        }
        return angle;
    }

    /** From 0 to a little: rises with a step and dies out slowly. */
    static float glow(int ticks, float partialTick) {
        float time = time(ticks, partialTick);
        float glow = 0;
        for (int step : STEPS) {
            float since = time - step;
            if (since <= 0) continue;
            float rise = Math.min(1, since / STEP);
            float left = Math.clamp(1 - (since - STEP) / GLOW_FADE, 0, 1);
            glow = Math.max(glow, GLOW * rise * rise * left * left);
        }
        return glow;
    }
}
