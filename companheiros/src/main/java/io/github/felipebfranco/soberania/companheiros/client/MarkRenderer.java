package io.github.felipebfranco.soberania.companheiros.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.felipebfranco.soberania.companheiros.SoberaniaCompanheiros;
import io.github.felipebfranco.soberania.companheiros.entity.SunMark;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The warnings on the floor. Orange burns, pale blue is safe; the inside fills up until the moment of the blow. */
class MarkRenderer extends EntityRenderer<SunMark> {
    private static final ResourceLocation RIM = texture("circulo"), FILL = texture("cheio"), LANE = texture("faixa"), FLAME = texture("onda");
    private static final int DANGER = 0xFF6A1E, SAFE = 0xBDF2FF;
    /** The same two, deeper: a shader pack washes out the pale ones. */
    private static final int DANGER_DEEP = 0xFF4A08, SAFE_DEEP = 0x1E8CFF;
    private static final int PIECES = 48;

    MarkRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static ResourceLocation texture(String name) {
        return SoberaniaCompanheiros.id("textures/entity/marca/" + name + ".png");
    }

    @Override
    public void render(SunMark mark, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int light) {
        float age = mark.tickCount + partialTick, done = Mth.clamp(age / mark.delay(), 0, 1), size = mark.size();
        float shown = Math.min(1, age / 4);
        stack.pushPose();
        switch (mark.kind()) {
            case CIRCLE -> {
                disc(stack, buffers, RIM, size, 0.06F, DANGER, shown, age * 1.5F);
                disc(stack, buffers, FILL, size * done, 0.05F, DANGER, 0.3F + 0.4F * done, 0);
            }
            case BLAZE -> {
                disc(stack, buffers, RIM, size, 0.03F, DANGER, shown, 0);
                disc(stack, buffers, FILL, size, 0.02F, DANGER, 0.12F + 0.45F * done, 0);
            }
            case SHELTER -> {
                disc(stack, buffers, RIM, size, 0.09F, SAFE, shown, -age * 1.5F);
                disc(stack, buffers, FILL, size, 0.08F, SAFE, 0.75F * shown, 0);
                wall(stack, buffers, FILL, size, 0, 3.5F, SAFE, 0.45F * shown, 0.5F, 1);
            }
            case WAVE -> {
                float radius = Math.min(size, age * SunMark.WAVE_SPEED);
                ring(stack, buffers, Math.max(0, radius - 1.6F), radius, DANGER);
                wall(stack, buffers, FLAME, radius, 0, 1.1F, 0xFFFFFF, 1, 0, Math.max(4, Math.round(radius * 3)));
            }
            case LANE -> lane(stack, buffers, mark.getViewYRot(partialTick), size, age, shown);
        }
        stack.popPose();
    }

    private static void disc(PoseStack stack, MultiBufferSource buffers, ResourceLocation texture, float radius, float height, int color, float alpha, float turn) {
        if (radius <= 0) return;
        VertexConsumer out = buffers.getBuffer(MarkLight.of(texture));
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(turn));
        PoseStack.Pose pose = stack.last();
        vertex(out, pose, -radius, height, -radius, 0, 0, color, alpha);
        vertex(out, pose, -radius, height, radius, 0, 1, color, alpha);
        vertex(out, pose, radius, height, radius, 1, 1, color, alpha);
        vertex(out, pose, radius, height, -radius, 1, 0, color, alpha);
        stack.popPose();
    }

    /** A flat band, bright outside and fading inwards. */
    private static void ring(PoseStack stack, MultiBufferSource buffers, float in, float out, int color) {
        VertexConsumer buffer = buffers.getBuffer(MarkLight.of(FILL));
        PoseStack.Pose pose = stack.last();
        for (int i = 0; i < PIECES; i++) {
            float a = Mth.TWO_PI * i / PIECES, b = Mth.TWO_PI * (i + 1) / PIECES;
            vertex(buffer, pose, Mth.cos(a) * in, 0.05F, Mth.sin(a) * in, 0.5F, 0.5F, color, 0);
            vertex(buffer, pose, Mth.cos(b) * in, 0.05F, Mth.sin(b) * in, 0.5F, 0.5F, color, 0);
            vertex(buffer, pose, Mth.cos(b) * out, 0.05F, Mth.sin(b) * out, 0.5F, 0.5F, color, 0.9F);
            vertex(buffer, pose, Mth.cos(a) * out, 0.05F, Mth.sin(a) * out, 0.5F, 0.5F, color, 0.9F);
        }
    }

    /** A round wall. With one copy of the texture it uses only its middle and fades upwards. */
    private static void wall(PoseStack stack, MultiBufferSource buffers, ResourceLocation texture, float radius, float from, float height, int color, float alpha, float u, int copies) {
        VertexConsumer out = buffers.getBuffer(MarkLight.of(texture));
        PoseStack.Pose pose = stack.last();
        boolean plain = copies == 1;
        int pieces = plain ? PIECES : copies * 2;
        for (int i = 0; i < pieces; i++) {
            float a = Mth.TWO_PI * i / pieces, b = Mth.TWO_PI * (i + 1) / pieces;
            float left = plain ? u : i % 2 * 0.5F, right = plain ? u : left + 0.5F, top = plain ? 0.5F : 0, bottom = plain ? 0.5F : 1;
            vertex(out, pose, Mth.cos(a) * radius, from, Mth.sin(a) * radius, left, bottom, color, alpha);
            vertex(out, pose, Mth.cos(b) * radius, from, Mth.sin(b) * radius, right, bottom, color, alpha);
            vertex(out, pose, Mth.cos(b) * radius, from + height, Mth.sin(b) * radius, right, top, color, plain ? 0 : alpha);
            vertex(out, pose, Mth.cos(a) * radius, from + height, Mth.sin(a) * radius, left, top, color, plain ? 0 : alpha);
        }
    }

    /** Arrows that run towards where the charge ends, one for each three blocks. */
    private static void lane(PoseStack stack, MultiBufferSource buffers, float yaw, float length, float age, float alpha) {
        VertexConsumer out = buffers.getBuffer(MarkLight.of(LANE));
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(-yaw));
        PoseStack.Pose pose = stack.last();
        float run = age * 0.06F % 1, half = 1.6F;
        for (float at = -run * 3; at < length; at += 3) {
            float from = Math.max(0, at), to = Math.min(length, at + 3);
            if (to <= from) continue;
            float v0 = 1 - (from - at) / 3, v1 = 1 - (to - at) / 3;
            vertex(out, pose, -half, 0.06F, from, 0, v0, DANGER, alpha);
            vertex(out, pose, -half, 0.06F, to, 0, v1, DANGER, alpha);
            vertex(out, pose, half, 0.06F, to, 1, v1, DANGER, alpha);
            vertex(out, pose, half, 0.06F, from, 1, v0, DANGER, alpha);
        }
        stack.popPose();
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float u, float v, int color, float alpha) {
        if (MarkLight.shaders()) color = color == DANGER ? DANGER_DEEP : color == SAFE ? SAFE_DEEP : color;
        out.addVertex(pose, x, y, z).setColor(color >> 16 & 255, color >> 8 & 255, color & 255, Math.round(255 * alpha)).setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(SunMark mark) {
        return RIM;
    }
}
