package io.github.felipebfranco.soberania.bridge.client.tools3d;

import org.joml.Matrix4f;

/**
 * How one piece of a weapon moves. Everything is a function of the tick and of the blow, so there is nothing to keep between frames. Each movement
 * has a period in whole ticks and ends where it began: the count of ticks may grow forever without a jump. {@code arte/armas3d/ver.py} does the same sums.
 *
 * @param pivot what the piece turns around, in model pixels from the hand
 * @param bob   how far it floats to each side, over {@code bobPeriod} ticks, starting at {@code bobPhase} of a turn
 * @param open  how far the blow throws it
 * @param spin  ticks of a full turn around the axis {@code spinAxis}; negative turns the other way, 0 does not turn
 * @param sway  degrees it sways at rest, over {@code swayPeriod} ticks, and {@code swayOpen} the blow adds, around the axis {@code swayAxis}
 * @param tilt  degrees it leans, always, around the axis {@code tiltAxis}
 */
record ToolMotion(float[] pivot, float[] bob, int bobPeriod, float bobPhase, float[] open, int spinAxis, int spin,
                  int swayAxis, float sway, float swayOpen, int swayPeriod, int tiltAxis, float tilt) {
    private static final float TURN = (float) (2 * Math.PI);
    /** The blow opens fast and closes slowly. */
    private static final double SNAP = 0.55;

    /** How open the weapon is, from 0 to 1, at this point of the swing of the arm, which also goes from 0 to 1. */
    static float openness(float swing) {
        return swing <= 0 || swing >= 1 ? 0 : (float) Math.sin(Math.PI * Math.pow(swing, SNAP));
    }

    /** From 0 to a full turn, in radians. */
    static float phase(long tick, float partial, int period) {
        return TURN * (Math.floorMod(tick, period) + partial) / period;
    }

    /** Puts in {@code out} where the piece is. Its corners are measured from the pivot. */
    Matrix4f at(long tick, float partial, float blow, Matrix4f out) {
        float wave = bobPeriod == 0 ? 0 : (float) Math.sin(phase(tick, partial, bobPeriod) + bobPhase * TURN);
        out.translation(pivot[0] + bob[0] * wave + open[0] * blow, pivot[1] + bob[1] * wave + open[1] * blow, pivot[2] + bob[2] * wave + open[2] * blow);
        turn(out, tiltAxis, tilt * TURN / 360);
        if (swayPeriod != 0) turn(out, swayAxis, (sway * (float) Math.sin(phase(tick, partial, swayPeriod)) + swayOpen * blow) * TURN / 360);
        if (spin != 0) turn(out, spinAxis, phase(tick, partial, Math.abs(spin)) * Integer.signum(spin));
        return out;
    }

    private static void turn(Matrix4f out, int axis, float angle) {
        if (angle == 0) return;
        switch (axis) {
            case 0 -> out.rotateX(angle);
            case 1 -> out.rotateY(angle);
            default -> out.rotateZ(angle);
        }
    }
}
