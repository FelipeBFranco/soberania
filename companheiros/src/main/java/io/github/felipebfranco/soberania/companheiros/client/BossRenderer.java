package io.github.felipebfranco.soberania.companheiros.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.felipebfranco.soberania.companheiros.entity.SunBoss;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * The same drawing as the companion, bigger, with a paint whose marks and disc shine and with light in the fur. In the last phase the
 * ball of light in the disc shows.
 */
class BossRenderer extends GeoEntityRenderer<SunBoss> {
    BossRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        addRenderLayer(new AuraLayer(this));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public void preRender(PoseStack poseStack, SunBoss boss, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer,
                          boolean isReRender, float partialTick, int light, int overlay, int color) {
        CompanionRenderer.show(model, "coleira", false);
        CompanionRenderer.show(model, "medalha", false);
        CompanionRenderer.show(model, "sol", boss.hasSun());
        if (!isReRender) {
            withScale(boss.scale());
            shadowRadius = boss.scale() * 0.55F;
        }
        super.preRender(poseStack, boss, model, buffers, buffer, isReRender, partialTick, light, overlay, color);
    }

    private static final class Model extends FixedModel<SunBoss> {
        Model() {
            super("okami", "okami_chefe");
        }

        /** Lying down, the clips move the head themselves. */
        @Override
        public void setCustomAnimations(SunBoss boss, long id, AnimationState<SunBoss> state) {
            GeoBone head = getAnimationProcessor().getBone("cabeca");
            if (head != null && boss.mode() == SunBoss.Mode.FIGHTING) CompanionRenderer.look(head, state);
        }
    }
}
