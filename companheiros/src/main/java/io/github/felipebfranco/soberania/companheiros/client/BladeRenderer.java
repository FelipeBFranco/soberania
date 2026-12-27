package io.github.felipebfranco.soberania.companheiros.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.felipebfranco.soberania.companheiros.entity.LightBlade;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

class BladeRenderer extends GeoEntityRenderer<LightBlade> {
    BladeRenderer(EntityRendererProvider.Context context) {
        super(context, new FixedModel<>("espada"));
        withScale(1.3F);
    }

    /** The point of the model looks at -z. */
    @Override
    protected void applyRotations(LightBlade blade, PoseStack poseStack, float age, float yaw, float partialTick, float scale) {
        poseStack.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partialTick, blade.yRotO, blade.getYRot())));
        poseStack.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, blade.xRotO, blade.getXRot())));
    }

    @Override
    public RenderType getRenderType(LightBlade blade, ResourceLocation texture, @Nullable MultiBufferSource buffers, float partialTick) {
        return RenderType.entityTranslucentEmissive(texture);
    }

    @Override
    protected int getBlockLightLevel(LightBlade blade, BlockPos pos) {
        return 15;
    }
}
