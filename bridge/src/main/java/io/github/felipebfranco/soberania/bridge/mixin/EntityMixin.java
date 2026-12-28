package io.github.felipebfranco.soberania.bridge.mixin;

import io.github.felipebfranco.soberania.bridge.shadow.Ghosts;
import io.github.felipebfranco.soberania.bridge.shadow.Legions;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * What creatures ask before choosing somebody or hitting everyone around. Told here that they are on the same side, a wither's heads, a
 * warden's anger and a boss's blast leave alone whom the legion is not fighting. And what everyone asks when bodies touch: a shadow does
 * not shove its bearer, nor get in the way.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void soberania$shadowsHaveSides(Entity other, CallbackInfoReturnable<Boolean> callback) {
        if (Legions.isTruce((Entity) (Object) this, other)) callback.setReturnValue(true);
    }

    /** Both ways: this is where the two of them are moved apart. */
    @Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void soberania$shadowsDoNotShove(Entity other, CallbackInfo callback) {
        if (Ghosts.pass((Entity) (Object) this, other)) callback.cancel();
    }

    /** For the ones as hard as a block. */
    @Inject(method = "canCollideWith", at = @At("HEAD"), cancellable = true)
    private void soberania$shadowsAreNoWall(Entity other, CallbackInfoReturnable<Boolean> callback) {
        if (Ghosts.pass((Entity) (Object) this, other)) callback.setReturnValue(false);
    }
}
