package io.github.felipebfranco.soberania.bridge.client.tools3d;

/** How the light of each metal behaves, from 0 to 1, at a height of the weapon (model pixels from the hand). */
enum ToolLight {
    /** Embers: all breathe together, slowly, and a warmer patch climbs the blade. */
    EMBER {
        @Override
        float at(float height, long tick, float partial, float blow) {
            return 0.55F + 0.25F * wave(tick, partial, 90, 0) + 0.2F * wave(tick, partial, 60, height / 22) + 0.4F * blow;
        }
    },
    /** Crystal: one wave after the other runs from the hand to the tip. */
    VEIN {
        @Override
        float at(float height, long tick, float partial, float blow) {
            float wave = 0.5F + 0.5F * wave(tick, partial, 50, height / 26);
            return 0.35F + 0.6F * wave * wave + 0.4F * blow;
        }
    },
    /** Sun: steady. */
    SUN {
        @Override
        float at(float height, long tick, float partial, float blow) {
            return 0.75F + 0.12F * wave(tick, partial, 80, 0) + 0.25F * blow;
        }
    };

    /** What a still weapon shows. */
    static final float STILL = 0.8F;
    /** What the ivory shows when the band of light is not over it. */
    static final float SWEEP_REST = 0.12F;
    private static final int SWEEP = 110;
    private static final float SWEEP_FROM = 4, SWEEP_TO = 70, SWEEP_WIDTH = 3.2F;

    abstract float at(float height, long tick, float partial, float blow);

    /** A band of light that crosses the ivory from the hand to the tip, then rests for about half the time. */
    static float sweep(float height, long tick, float partial, float blow) {
        float band = SWEEP_FROM + (SWEEP_TO - SWEEP_FROM) * (Math.floorMod(tick, SWEEP) + partial) / SWEEP;
        float off = Math.abs(height - band) / SWEEP_WIDTH;
        return Math.max(SWEEP_REST + 0.6F * blow, off >= 1 ? 0 : 0.9F * (1 - off * off));
    }

    private static float wave(long tick, float partial, int period, float lag) {
        return (float) Math.sin(ToolMotion.phase(tick, partial, period) - lag * 2 * Math.PI);
    }
}
