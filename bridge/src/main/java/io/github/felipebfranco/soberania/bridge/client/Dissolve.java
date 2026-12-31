package io.github.felipebfranco.soberania.bridge.client;

/**
 * The arithmetic of a creature coming apart: what is left of each of its faces above the cut, and in what color. Nothing of the game in here.
 */
final class Dissolve {
    /**
     * What the creature's own colors are multiplied by, and what is added on top of them. The first takes the green out of a zombie and the
     * light out of a dragon; the second makes it purple whatever it was, even black.
     */
    static final int BODY = 0x682070, GLOW = 0xA030F0, BODY_RIM = 0x702810, GLOW_RIM = 0xFFB030;

    /** One corner of a face, with all that travels with it. {@code height} is measured from the cut, along the creature's own up. */
    record Corner(float x, float y, float z, float height, int color, float u, float v, int light, int overlay, float nx, float ny, float nz) {
        Corner towards(Corner other, float part) {
            return new Corner(mix(x, other.x, part), mix(y, other.y, part), mix(z, other.z, part), mix(height, other.height, part),
                blend(color, other.color, part), mix(u, other.u, part), mix(v, other.v, part), light, overlay, nx, ny, nz);
        }
    }

    interface Out {
        void corner(Corner corner);
    }

    private Dissolve() {}

    private static float mix(float a, float b, float part) {
        return a + (b - a) * part;
    }

    /** Between two colors, each with its alpha. */
    static int blend(int a, int b, float part) {
        int all = 0;
        for (int shift = 0; shift < 32; shift += 8) all |= Math.round(mix(a >>> shift & 255, b >>> shift & 255, part)) << shift;
        return all;
    }

    /**
     * Cuts a face at the height of the cut and again where the golden rim ends, so that the gold does not run up a tall face.
     * What is below is gone.
     */
    static void cut(Corner[] face, float rim, Out out) {
        float lowest = Float.MAX_VALUE, highest = -Float.MAX_VALUE;
        for (Corner corner : face) {
            lowest = Math.min(lowest, corner.height);
            highest = Math.max(highest, corner.height);
        }
        if (highest <= 0) return;
        if (lowest >= rim) {
            quads(face, face.length, out);
            return;
        }
        Corner[] left = new Corner[face.length + 1], part = new Corner[face.length + 2];
        int kept = lowest >= 0 ? copy(face, left) : keep(face, face.length, 0, 1, left);
        quads(part, keep(left, kept, rim, -1, part), out);
        if (highest > rim) quads(part, keep(left, kept, rim, 1, part), out);
    }

    private static int copy(Corner[] from, Corner[] to) {
        System.arraycopy(from, 0, to, 0, from.length);
        return from.length;
    }

    /** The part of a flat shape on one side of a height. */
    private static int keep(Corner[] from, int count, float height, int side, Corner[] to) {
        int kept = 0;
        for (int i = 0; i < count; i++) {
            Corner a = from[i], b = from[(i + 1) % count];
            float da = (a.height - height) * side, db = (b.height - height) * side;
            if (da >= 0) to[kept++] = a;
            if (da > 0 && db < 0 || da < 0 && db > 0) to[kept++] = a.towards(b, da / (da - db));
        }
        return kept;
    }

    /** The game only takes four corners at a time. */
    private static void quads(Corner[] shape, int count, Out out) {
        for (int i = 1; i + 1 < count; i += 2) {
            out.corner(shape[0]);
            out.corner(shape[i]);
            out.corner(shape[i + 1]);
            out.corner(shape[Math.min(i + 2, count - 1)]);
        }
    }

    /** @param tint how far into the flash it is, from 0 to 1 */
    static int body(int own, float height, float rim, float tint) {
        return times(own, blend(0xFFFFFFFF, 0xFF000000 | blend(BODY_RIM, BODY, Math.clamp(height / rim, 0, 1)), tint));
    }

    /** Added over the body: how strong it is, is in the color itself. */
    static int glow(float height, float rim, float tint) {
        return 0xFF000000 | blend(0, blend(GLOW_RIM, GLOW, Math.clamp(height / rim, 0, 1)), tint);
    }

    /** Laid over the body: how strong it is, is in the alpha. */
    static int paint(float height, float rim, float tint) {
        return Math.round(190 * tint) << 24 | blend(GLOW_RIM, GLOW, Math.clamp(height / rim, 0, 1)) & 0xFFFFFF;
    }

    static int times(int a, int b) {
        int all = 0;
        for (int shift = 0; shift < 32; shift += 8) all |= Math.round((a >>> shift & 255) * (b >>> shift & 255) / 255F) << shift;
        return all;
    }
}
