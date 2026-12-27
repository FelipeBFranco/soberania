package io.github.felipebfranco.soberania.companheiros.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.felipebfranco.soberania.companheiros.entity.SunBoss;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Adds a little of its own light to the fur, slowly breathing. The game shades the sides of every creature down to a flat grey; this
 * brings the white back by day, and in the dark leaves only a faint glow.
 */
class AuraLayer extends GeoRenderLayer<SunBoss> {
    AuraLayer(GeoRenderer<SunBoss> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack stack, SunBoss boss, BakedGeoModel model, @Nullable RenderType type, MultiBufferSource buffers, @Nullable VertexConsumer buffer,
                       float partialTick, int light, int overlay) {
        float around = Math.max(LightTexture.sky(light) * skyLight(boss, partialTick), LightTexture.block(light)) / 15F;
        float strength = Mth.lerp(around, 0.11F, 0.34F) * (1 + 0.12F * Mth.sin((boss.tickCount + partialTick) * 0.08F));
        // Warmer in the last phase, when the disc is a sun.
        int red = Math.round(255 * strength), green = Math.round(red * (boss.hasSun() ? 0.86F : 0.97F)), blue = Math.round(red * (boss.hasSun() ? 0.62F : 0.9F));
        RenderType aura = RenderType.eyes(getTextureResource(boss));
        getRenderer().reRender(model, stack, buffers, boss, aura, buffers.getBuffer(aura), partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
            0xFF000000 | red << 16 | green << 8 | blue);
    }

    /** 1 at noon, near 0 at night. */
    private static float skyLight(SunBoss boss, float partialTick) {
        return Mth.clamp(Mth.cos(boss.level().getTimeOfDay(partialTick) * Mth.TWO_PI) * 2 + 0.5F, 0, 1);
    }
}
