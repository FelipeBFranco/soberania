package io.github.felipebfranco.soberania.bridge.mixin;

import io.github.felipebfranco.soberania.bridge.shadow.Legions;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The sun does not burn a shadow. */
@Mixin(Mob.class)
public abstract class MobMixin {
    @Inject(method = "isSunBurnTick", at = @At("HEAD"), cancellable = true)
    private void soberania$shadowsWalkInTheSun(CallbackInfoReturnable<Boolean> callback) {
        Mob self = (Mob) (Object) this;
        if (!self.level().isClientSide() && Legions.ownerOf(self) != null) callback.setReturnValue(false);
    }
}
