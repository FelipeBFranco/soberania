package io.github.felipebfranco.soberania.bridge.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Between a creature of any mod and the screen: what is below a height is left out, so that the creature is eaten from the feet up (or above
 * it, when it is being put back together), and what is left turns purple, golden at the edge. It only touches faces on their way, so it works with whatever draws the creature and
 * with the shaders.
 */
final class DissolvingBuffers implements MultiBufferSource {
    /** How big a creature is really drawn, whatever its box says: what it is measured with goes along with it from frame to frame. */
    static final class Size {
        float bottom, top, reach;

        Size(float height, float reach) {
            top = height;
            this.reach = reach;
        }
    }

    private final MultiBufferSource target;
    /** Draws this over the creature instead of the creature itself. */
    @Nullable private final RenderType glow;
    /** Filled in as the creature goes by, or null when it is not to be measured. */
    @Nullable private final Size size;
    private final Vector3f up = new Vector3f(), base = new Vector3f();
    private final float height, tint, rim;
    /** Keeps what is below the height, and not above: a creature being put back together from the feet up. */
    private final boolean below;
    /** The light is laid over the creature instead of added to it. */
    private final boolean painted;
    /** Only one layer shines. The others lie right on top of it, and all their light together would be white. */
    @Nullable private RenderType shining;

    /**
     * @param pose the pose the creature is about to be drawn with: where the ground is in it, and which way is up
     * @param height of the cut, above the creature's feet
     * @param tint how purple, from 0 to 1
     * @param rim how tall the golden edge is
     */
    DissolvingBuffers(MultiBufferSource target, PoseStack.Pose pose, double x, double y, double z, float height, float tint, float rim, @Nullable RenderType glow, @Nullable Size size) {
        this(target, pose, x, y, z, height, false, tint, rim, glow, false, size);
    }

    /**
     * @param below keeps what is below the height instead of what is above
     * @param painted the glow is laid over, and then every layer has it: a player is drawn by many mods, one on top of the other, and added it would all be white
     */
    DissolvingBuffers(MultiBufferSource target, PoseStack.Pose pose, double x, double y, double z, float height, boolean below, float tint, float rim, @Nullable RenderType glow, boolean painted, @Nullable Size size) {
        this.target = target;
        this.glow = glow;
        this.size = size;
        this.height = height;
        this.below = below;
        this.painted = painted;
        this.tint = tint;
        this.rim = rim;
        Matrix4f matrix = pose.pose();
        matrix.transformDirection(0, 1, 0, up).normalize();
        matrix.transformPosition((float) x, (float) y, (float) z, base);
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        // The round shadow on the ground belongs to one who stands on it.
        if (type.toString().contains("entity_shadow")) return Nothing.HERE;
        boolean body = type.format() == DefaultVertexFormat.NEW_ENTITY && type.mode() == VertexFormat.Mode.QUADS;
        if (glow == null) return body ? new Faces(target.getBuffer(type)) : target.getBuffer(type);
        if (!body || !painted && shining != null && shining != type) return Nothing.HERE;
        shining = type;
        return new Faces(target.getBuffer(glow));
    }

    /** Waits for the four corners of a face, and lets through what is left of it. */
    private final class Faces implements VertexConsumer {
        private static final int COLOR = 1, UV = 2, OVERLAY = 4, LIGHT = 8, NORMAL = 16, ALL = 31;
        private final VertexConsumer out;
        private final Dissolve.Corner[] face = new Dissolve.Corner[4];
        private int count, has;
        private float x, y, z, u, v, nx, ny, nz;
        private int color, light, overlay;

        Faces(VertexConsumer out) {
            this.out = out;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.x = x;
            this.y = y;
            this.z = z;
            has = 0;
            return this;
        }

        private VertexConsumer got(int what) {
            has |= what;
            if (has != ALL) return this;
            has = 0;
            float dx = x - base.x, dy = y - base.y, dz = z - base.z;
            float tall = dx * up.x + dy * up.y + dz * up.z;
            if (size != null) {
                size.bottom = Math.min(size.bottom, tall);
                size.top = Math.max(size.top, tall);
                size.reach = Math.max(size.reach, (float) Math.sqrt(Math.max(0, dx * dx + dy * dy + dz * dz - tall * tall)));
            }
            face[count++] = new Dissolve.Corner(x, y, z, below ? height - tall : tall - height, color, u, v, light, overlay, nx, ny, nz);
            if (count < 4) return this;
            count = 0;
            Dissolve.cut(face, rim, this::write);
            return this;
        }

        private void write(Dissolve.Corner corner) {
            int own = glow == null ? Dissolve.body(corner.color(), corner.height(), rim, tint) : painted ? Dissolve.paint(corner.height(), rim, tint) : Dissolve.glow(corner.height(), rim, tint);
            // It shines by itself, and no longer blushes from the last blow.
            int block = Math.max(corner.light() & 0xFFFF, (int) (LightTexture.FULL_BLOCK * tint));
            out.addVertex(corner.x(), corner.y(), corner.z(), own, corner.u(), corner.v(), OverlayTexture.NO_OVERLAY, block | corner.light() & 0xFFFF0000,
                corner.nx(), corner.ny(), corner.nz());
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            color = (alpha & 255) << 24 | (red & 255) << 16 | (green & 255) << 8 | blue & 255;
            return got(COLOR);
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.u = u;
            this.v = v;
            return got(UV);
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            overlay = u & 0xFFFF | v << 16;
            return got(OVERLAY);
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            light = u & 0xFFFF | v << 16;
            return got(LIGHT);
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            nx = x;
            ny = y;
            nz = z;
            return got(NORMAL);
        }
    }

    enum Nothing implements VertexConsumer {
        HERE;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }
}
