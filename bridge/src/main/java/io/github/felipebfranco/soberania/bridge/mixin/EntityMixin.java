package io.github.felipebfranco.soberania.bridge.mixin;

import io.github.felipebfranco.soberania.bridge.shadow.Legions;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * What creatures ask before choosing somebody or hitting everyone around. Told here that they are on the same side, a wither's heads, a
 * warden's anger and a boss's blast leave alone whom the legion is not fighting.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void soberania$shadowsHaveSides(Entity other, CallbackInfoReturnable<Boolean> callback) {
        if (Legions.isTruce((Entity) (Object) this, other)) callback.setReturnValue(true);
    }
}
