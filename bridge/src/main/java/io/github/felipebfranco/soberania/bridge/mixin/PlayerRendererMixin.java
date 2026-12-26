package io.github.felipebfranco.soberania.bridge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.felipebfranco.soberania.bridge.compat.AdaptabilityWatch;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The wheel of the dharma floats right where the name is written: whoever has one gets the name above it. */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {
    @Unique
    private static final float soberania$ABOVE_WHEEL = 0.4F;

    @Inject(
        method = "renderNameTag(Lnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/network/chat/Component;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IF)V",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void soberania$nameAboveWheel(AbstractClientPlayer player, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partialTick, CallbackInfo callback) {
        if (AdaptabilityWatch.skillOf(player) != null) pose.translate(0, soberania$ABOVE_WHEEL * player.getScale(), 0);
    }
}
