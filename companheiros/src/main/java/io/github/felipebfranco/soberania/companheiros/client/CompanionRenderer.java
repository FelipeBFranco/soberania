package io.github.felipebfranco.soberania.companheiros.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.felipebfranco.soberania.companheiros.entity.Companion;
import io.github.felipebfranco.soberania.companheiros.entity.Mount;
import io.github.felipebfranco.soberania.companheiros.entity.Species;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Collar and saddle are bones of the model that only show when worn. */
class CompanionRenderer extends GeoEntityRenderer<Companion> {
    CompanionRenderer(EntityRendererProvider.Context context, Species species) {
        super(context, new Model(species.id()));
        shadowRadius = species.width() * 0.6F;
        if (species.glows()) addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public void preRender(PoseStack poseStack, Companion pet, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer,
                          boolean isReRender, float partialTick, int light, int overlay, int color) {
        show(model, "coleira", pet.isTame());
        show(model, "medalha", pet.isTame());
        show(model, "sol", false);
        show(model, "sela", pet instanceof Mount mount && mount.isSaddled());
        if (!isReRender) {
            float scale = pet.getAgeScale();
            withScale(scale * pet.species().scale());
            shadowRadius = pet.species().width() * 0.6F * scale;
        }
        super.preRender(poseStack, pet, model, buffers, buffer, isReRender, partialTick, light, overlay, color);
    }

    static void show(BakedGeoModel model, String bone, boolean visible) {
        model.getBone(bone).ifPresent(it -> it.setHidden(!visible));
    }

    /** The collar is painted in grey and takes the color of the dye. */
    @Override
    public void renderRecursively(PoseStack poseStack, Companion pet, GeoBone bone, RenderType type, MultiBufferSource buffers, VertexConsumer buffer,
                                  boolean isReRender, float partialTick, int light, int overlay, int color) {
        if (!isReRender && bone.getName().equals("coleira")) color = color & 0xFF000000 | pet.collar().getTextureDiffuseColor() & 0xFFFFFF;
        super.renderRecursively(poseStack, pet, bone, type, buffers, buffer, isReRender, partialTick, light, overlay, color);
    }

    /** Turns the head to where the creature looks. */
    static void look(GeoBone head, AnimationState<?> state) {
        EntityModelData look = state.getData(DataTickets.ENTITY_MODEL_DATA);
        if (look == null) return;
        head.setRotX(head.getInitialSnapshot().getRotX() + Mth.clamp(look.headPitch(), -40, 40) * Mth.DEG_TO_RAD);
        head.setRotY(head.getInitialSnapshot().getRotY() + Mth.clamp(look.netHeadYaw(), -60, 60) * Mth.DEG_TO_RAD);
    }

    private static final class Model extends FixedModel<Companion> {
        Model(String name) {
            super(name);
        }

        /** No animation touches the head itself, so it is free to look around. Young ones have bigger heads. */
        @Override
        public void setCustomAnimations(Companion pet, long id, AnimationState<Companion> state) {
            GeoBone head = getAnimationProcessor().getBone("cabeca");
            if (head == null) return;
            look(head, state);
            float size = pet.isBaby() ? 1.35F : 1;
            head.setScaleX(size);
            head.setScaleY(size);
            head.setScaleZ(size);
        }
    }
}
