package io.github.felipebfranco.soberania.bridge.client;

/**
 * One adaptation of a wheel of the dharma: it jerks into motion, stops dead on the next spoke with a small recoil, and the glow dies out.
 * A strong one jumps spoke by spoke, on the beats of its sound, and stops with the last.
 * Every turn is a whole number of spokes, so a wheel that has finished looks just like one that never turned. Times are in ticks, with
 * fractions; angles in degrees.
 */
final class WheelSpin {
    static final float SPOKE = 45;
    static final int TURN = 5;
    static final int STRONG_TURN = 31;

    private static final int STRONG_SPOKES = 10;
    private static final float GLOW_FADE = 20;
    private static final float STRONG_GLOW_FADE = 34;
    private static final float RECOIL = 4;
    private static final float RECOIL_DEGREES = 5;

    private float startedAt;
    private float turn;
    private int jumps;
    private float fade;
    private float fromAngle;
    private float toAngle;
    private float fromGlow;
    private boolean strong;

    WheelSpin(float now, boolean strong) {
        start(now, strong);
    }

    /** Another adaptation before the glow is gone: the wheel goes on from where it is. */
    void again(float now, boolean strong) {
        fromAngle = angle(now);
        fromGlow = glow(now);
        start(now, strong);
    }

    private void start(float now, boolean strong) {
        startedAt = now;
        jumps = strong ? STRONG_SPOKES : 1;
        toAngle += SPOKE * jumps;
        turn = strong ? STRONG_TURN : TURN;
        // The flash of a strong turn is not cut short by a common one.
        this.strong |= strong;
        fade = this.strong ? STRONG_GLOW_FADE : GLOW_FADE;
    }

    boolean isOver(float now) {
        return now >= startedAt + turn + fade;
    }

    boolean isTurning(float now) {
        return now < startedAt + turn;
    }

    boolean isStrong() {
        return strong;
    }

    float angle(float now) {
        float time = now - startedAt;
        if (time < turn) {
            float done = Math.max(0, time / turn) * jumps;
            int whole = (int) done;
            float jump = done - whole;
            return fromAngle + (toAngle - fromAngle) * (whole + jump * jump) / jumps;
        }
        float after = (time - turn) / RECOIL;
        return after >= 1 ? toAngle : toAngle - RECOIL_DEGREES * (float) Math.sin(after * Math.PI) * (1 - after);
    }

    /** From 0 to 1: rises with the turn, is full when the wheel stops, then dies out. */
    float glow(float now) {
        float time = now - startedAt;
        if (time < turn) {
            float done = Math.max(0, time / turn);
            return Math.max(fromGlow, done * done);
        }
        float left = Math.max(0, 1 - (time - turn) / fade);
        return left * left;
    }
}
