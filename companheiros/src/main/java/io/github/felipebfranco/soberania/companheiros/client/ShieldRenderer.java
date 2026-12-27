package io.github.felipebfranco.soberania.companheiros.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.felipebfranco.soberania.companheiros.entity.LightShield;
import io.github.felipebfranco.soberania.companheiros.entity.SunBoss;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

/**
 * Drawn around the protected body where this client sees it, so it never trails behind. Whoever is inside, in first person, only
 * sees faint tips of the flames at the lower edge of the screen, and nothing when looking down.
 */
class ShieldRenderer extends GeoEntityRenderer<LightShield> {
    ShieldRenderer(EntityRendererProvider.Context context) {
        super(context, new FixedModel<>("escudo"));
    }

    @Override
    public void render(LightShield shield, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        Entity body = shield.protectedBody();
        if (body == null) return;
        Vec3 offset = body.getPosition(partialTick).subtract(shield.getPosition(partialTick));
        float scale = Math.max(0.6F, Math.max(body.getBbHeight() / 1.8F, body.getBbWidth() / 1.2F));
        // The wolf is much longer than its box.
        if (body instanceof SunBoss) scale = 3.4F;
        withScale(scale);
        double middle = body.getBbHeight() / 2;
        if (seenFromInside(shield)) {
            if (insideAlpha(body, partialTick) <= 0) return;
            // The tips stay the same angle below the eyes, about 30 degrees, whatever the pose.
            middle = body.getEyeHeight() - 0.42 * scale;
        }
        poseStack.pushPose();
        poseStack.translate(offset.x, offset.y + middle, offset.z);
        super.render(shield, yaw, partialTick, poseStack, buffers, light);
        poseStack.popPose();
    }

    private static boolean seenFromInside(LightShield shield) {
        Minecraft game = Minecraft.getInstance();
        return game.options.getCameraType().isFirstPerson() && shield.protectedBody() == game.getCameraEntity();
    }

    /** Fades out from 10 to 25 degrees down, before the flames get to the crosshair. */
    private static float insideAlpha(Entity body, float partialTick) {
        return 0.4F * Mth.clamp((25 - body.getViewXRot(partialTick)) / 15, 0, 1);
    }

    @Override
    public Color getRenderColor(LightShield shield, float partialTick, int light) {
        Entity body = shield.protectedBody();
        return body != null && seenFromInside(shield) ? Color.ofRGBA(1, 1, 1, insideAlpha(body, partialTick)) : super.getRenderColor(shield, partialTick, light);
    }

    /** From inside, hoops and panes would cross the view. */
    @Override
    public void preRender(PoseStack poseStack, LightShield shield, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer,
                          boolean isReRender, float partialTick, int light, int overlay, int color) {
        boolean inside = seenFromInside(shield) || shield.protectedBody() instanceof SunBoss boss
            && Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(boss.position().add(0, 2, 0)) < 5.5;
        for (String bone : new String[] {"vidro", "aro_a", "aro_b"}) model.getBone(bone).ifPresent(it -> it.setHidden(inside));
        super.preRender(poseStack, shield, model, buffers, buffer, isReRender, partialTick, light, overlay, color);
    }

    @Override
    public RenderType getRenderType(LightShield shield, ResourceLocation texture, @Nullable MultiBufferSource buffers, float partialTick) {
        return RenderType.entityTranslucentEmissive(texture);
    }

    @Override
    protected int getBlockLightLevel(LightShield shield, BlockPos pos) {
        return 15;
    }
}
