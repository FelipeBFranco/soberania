package io.github.felipebfranco.soberania.bridge.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Between a creature of any mod and the screen: what is below a height is pressed flat against it, so that the creature is eaten from the
 * feet up, and what is left turns purple, golden at the edge. It only touches corners and colors on their way, so it works with whatever
 * draws the creature and with the shaders.
 */
final class DissolvingBuffers implements MultiBufferSource {
    private static final int PURPLE = 0xB45CFF, GOLD = 0xFFD36B;

    private final MultiBufferSource target;
    /** Draws this over the creature instead of the creature itself. */
    @Nullable private final RenderType glow;
    private final Vector3f up = new Vector3f(), cut = new Vector3f();
    private final float tint, edge;

    /**
     * @param base the pose the creature is about to be drawn with: where the ground is in it, and which way is up
     * @param height of the cut, above the middle of this pose
     * @param tint how purple, from 0 to 1
     * @param edge how tall the golden rim is
     */
    DissolvingBuffers(MultiBufferSource target, PoseStack.Pose base, double x, double y, double z, float height, float tint, float edge, @Nullable RenderType glow) {
        this.target = target;
        this.glow = glow;
        this.tint = tint;
        this.edge = edge;
        Matrix4f pose = base.pose();
        pose.transformDirection(0, 1, 0, up).normalize();
        pose.transformPosition((float) x, (float) y + height, (float) z, cut);
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        boolean body = type.format() == DefaultVertexFormat.NEW_ENTITY && type.mode() == VertexFormat.Mode.QUADS;
        // The round shadow on the ground would be carried up with the feet.
        if (type.toString().contains("entity_shadow")) return Nothing.HERE;
        if (glow != null) return body ? new Corner(target.getBuffer(glow)) : Nothing.HERE;
        return body ? new Corner(target.getBuffer(type)) : target.getBuffer(type);
    }

    private final class Corner implements VertexConsumer {
        private final VertexConsumer out;
        /** How close to the cut the corner being written is, from 0 to 1. */
        private float near;

        Corner(VertexConsumer out) {
            this.out = out;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            float above = (x - cut.x) * up.x + (y - cut.y) * up.y + (z - cut.z) * up.z;
            float lift = Math.max(0, -above);
            near = Mth.clamp(1 - above / edge, 0, 1);
            out.addVertex(x + up.x * lift, y + up.y * lift, z + up.z * lift);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            int to = near > 0.5F ? GOLD : PURPLE;
            if (glow != null) {
                // Light added over it: how strong it is is in the color itself.
                out.setColor(mix(0, to >> 16 & 255, tint), mix(0, to >> 8 & 255, tint), mix(0, to & 255, tint), 255);
                return this;
            }
            float much = Math.max(tint, near);
            out.setColor(mix(red, to >> 16 & 255, much), mix(green, to >> 8 & 255, much), mix(blue, to & 255, much), alpha);
            return this;
        }

        private static int mix(int from, int to, float much) {
            return Mth.clamp(Math.round(Mth.lerp(much, from, to)), 0, 255);
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            out.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            out.setUv1(u, v);
            return this;
        }

        /** It shines by itself. */
        @Override
        public VertexConsumer setUv2(int u, int v) {
            out.setUv2(LightTexture.FULL_BLOCK, Math.max(v, (int) (LightTexture.FULL_BLOCK * tint)));
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            out.setNormal(x, y, z);
            return this;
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
