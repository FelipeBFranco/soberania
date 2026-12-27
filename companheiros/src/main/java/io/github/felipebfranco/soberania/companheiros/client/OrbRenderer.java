package io.github.felipebfranco.soberania.companheiros.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.felipebfranco.soberania.companheiros.temple.SunOrb;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The game's own picture of an experience orb, in gold instead of green. */
class OrbRenderer extends EntityRenderer<SunOrb> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/experience_orb.png");

    OrbRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SunOrb orb, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int light) {
        int icon = orb.value() >= 617 ? 8 : orb.value() >= 307 ? 7 : orb.value() >= 73 ? 5 : 3;
        float u = icon % 4 / 4F, v = icon / 4 / 4F;
        int green = 170 + (int) (60 * Mth.sin((orb.tickCount + partialTick) / 2));
        stack.pushPose();
        stack.translate(0, 0.1, 0);
        stack.mulPose(entityRenderDispatcher.cameraOrientation());
        stack.scale(0.4F, 0.4F, 0.4F);
        VertexConsumer out = buffers.getBuffer(RenderType.itemEntityTranslucentCull(TEXTURE));
        PoseStack.Pose pose = stack.last();
        vertex(out, pose, -0.5F, -0.25F, green, u, v + 0.25F);
        vertex(out, pose, 0.5F, -0.25F, green, u + 0.25F, v + 0.25F);
        vertex(out, pose, 0.5F, 0.75F, green, u + 0.25F, v);
        vertex(out, pose, -0.5F, 0.75F, green, u, v);
        stack.popPose();
        super.render(orb, yaw, partialTick, stack, buffers, light);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, int green, float u, float v) {
        out.addVertex(pose, x, y, 0).setColor(255, green, 60, 190).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(SunOrb orb) {
        return TEXTURE;
    }
}
