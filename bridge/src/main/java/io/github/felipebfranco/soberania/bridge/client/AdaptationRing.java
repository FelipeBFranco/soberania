package io.github.felipebfranco.soberania.bridge.client;

/** The movement of one ring: it pops up, turns one tooth with a snap and fades. Times are in ticks, with fractions. */
final class AdaptationRing {
    /** One tooth of the gear in the texture. */
    static final float STEP_DEGREES = 30;
    /** A new ring is seen standing still for a moment before it turns. */
    static final int WINDUP = 3;

    private static final float FADE_IN = 3;
    private static final float FADE_OUT = 9;
    private static final float TURN = 6;
    private static final float LIFE = 27;
    private static final float IMMUNE_LIFE = 37;
    private static final float GROW = 5;
    private static final float IMMUNE_SIZE = 1.45F;

    private float shownAt;
    private float turnAt;
    private float endsAt;
    private float fromAngle;
    private float toAngle;
    private boolean immune;
    private float immuneAt;

    AdaptationRing(float now, boolean immune) {
        shownAt = now;
        turn(now, now + WINDUP, immune);
    }

    /** Another adaptation while the ring is still there: it turns once more from where it is. */
    void turnAgain(float now, boolean immune) {
        // Keeps the opacity it had if it was already fading.
        shownAt = now - alpha(now) * FADE_IN;
        fromAngle = angle(now);
        turn(now, now, immune);
    }

    private void turn(float now, float turnAt, boolean immune) {
        this.turnAt = turnAt;
        toAngle += STEP_DEGREES;
        if (immune && !this.immune) {
            this.immune = true;
            immuneAt = now;
        }
        endsAt = turnAt + (this.immune ? IMMUNE_LIFE : LIFE);
    }

    boolean isOver(float now) {
        return now >= endsAt;
    }

    float alpha(float now) {
        return Math.min(ramp((now - shownAt) / FADE_IN), ramp((endsAt - now) / FADE_OUT));
    }

    /** Goes a little past the tooth and falls back into place. */
    float angle(float now) {
        float left = ramp((now - turnAt) / TURN) - 1;
        float eased = 1 + 2.7F * left * left * left + 1.7F * left * left;
        return fromAngle + (toAngle - fromAngle) * eased;
    }

    float size(float now) {
        float popped = 0.7F + 0.3F * ramp((now - shownAt) / FADE_IN);
        return immune ? popped * (1 + (IMMUNE_SIZE - 1) * ramp((now - immuneAt) / GROW)) : popped;
    }

    boolean isImmune() {
        return immune;
    }

    /** From 0 to 1 while the glow of the immunity spreads. */
    float glow(float now) {
        return ramp((now - immuneAt) / IMMUNE_LIFE);
    }

    private static float ramp(float value) {
        return Math.max(0, Math.min(1, value));
    }
}
