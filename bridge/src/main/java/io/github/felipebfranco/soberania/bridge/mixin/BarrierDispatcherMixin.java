package io.github.felipebfranco.soberania.bridge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.felipebfranco.soberania.bridge.client.BarrierScenes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A creature the capital's barrier caught is drawn coming apart, whatever its mod draws it with. */
@Mixin(EntityRenderDispatcher.class)
public abstract class BarrierDispatcherMixin {
    @ModifyVariable(
        method = "render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At("HEAD"), argsOnly = true)
    private MultiBufferSource soberania$comeApart(MultiBufferSource buffers, Entity entity, double x, double y, double z, float yaw, float partialTick, PoseStack pose) {
        return BarrierScenes.dissolving(entity, buffers, pose, x, y, z, partialTick);
    }
}
