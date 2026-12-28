package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.felipebfranco.soberania.bridge.compat.GroupPeace;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A sword also reaches whoever is beside its target. Somebody of the same group there is left out, push and all. */
@Mixin(Player.class)
public abstract class PlayerSweepMixin {
    @WrapOperation(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean soberania$sweepSparesTheGroup(Player striker, Entity near, Operation<Boolean> original) {
        return original.call(striker, near) || GroupPeace.spares(striker, near);
    }
}
