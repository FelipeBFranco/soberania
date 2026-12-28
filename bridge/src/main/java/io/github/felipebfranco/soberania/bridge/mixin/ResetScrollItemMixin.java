package io.github.felipebfranco.soberania.bridge.mixin;

import io.github.felipebfranco.soberania.bridge.adaptability.Absorption;
import io.github.manasmods.tensura.item.misc.ResetScrollItem;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every way of starting over in Tensura goes through one of these three, the scroll and the command alike. */
@Mixin(ResetScrollItem.class)
public abstract class ResetScrollItemMixin {
    @Inject(method = {"resetEverything", "resetRace"}, at = @At("RETURN"))
    private static void soberania$startedOver(ServerPlayer player, CallbackInfo callback) {
        Absorption.onStartedOver(player);
    }

    @Inject(method = "resetSkill(Lnet/minecraft/server/level/ServerPlayer;Z)V", at = @At("RETURN"))
    private static void soberania$skillsStartedOver(ServerPlayer player, boolean coverEnergy, CallbackInfo callback) {
        Absorption.onStartedOver(player);
    }
}
