package io.github.felipebfranco.soberania.bridge.mixin;

import io.github.felipebfranco.soberania.bridge.client.ClientGhosts;
import io.github.felipebfranco.soberania.bridge.client.ShadowScenes;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A shadow coming out of the ground is drawn lower than it is, whatever its mod draws it with. */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @ModifyVariable(
        method = "render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private double soberania$riseFromTheShadow(double y, Entity entity, double x, double sameY, double z, float yaw, float partialTick) {
        return y - ShadowScenes.depthOf(entity, partialTick);
    }

    /** Nor is one drawn while its bearer looks from inside it. */
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void soberania$seeFromInsideTheShadow(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> callback) {
        if (ClientGhosts.blinds(entity, x, y, z)) callback.setReturnValue(false);
    }
}
