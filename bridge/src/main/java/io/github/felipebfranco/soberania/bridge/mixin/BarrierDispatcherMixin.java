package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.felipebfranco.soberania.bridge.client.BarrierScenes;
import io.github.felipebfranco.soberania.bridge.client.PassageScenes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A creature the capital's barrier caught, or a player on the way to the capital, is drawn coming apart, whatever its mod draws it with. */
@Mixin(EntityRenderDispatcher.class)
public abstract class BarrierDispatcherMixin {
    @ModifyVariable(
        method = "render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At("HEAD"), argsOnly = true)
    private MultiBufferSource soberania$comeApart(MultiBufferSource buffers, Entity entity, double x, double y, double z, float yaw, float partialTick, PoseStack pose) {
        return BarrierScenes.dissolving(entity, PassageScenes.dissolving(entity, buffers, pose, x, y, z, partialTick), pose, x, y, z, partialTick);
    }

    /** The flames of one that was burning would stay in the air, whole and orange. */
    @ModifyExpressionValue(
        method = "render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;displayFireAnimation()Z"))
    private boolean soberania$putOut(boolean burning, @Local(argsOnly = true) Entity entity) {
        return burning && !BarrierScenes.isDissolving(entity) && !PassageScenes.isDissolving(entity);
    }
}
