package io.github.felipebfranco.soberania.bridge.mixin;

import io.github.felipebfranco.soberania.bridge.shadow.Ghosts;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What the bearer shoots goes through the shadows, and what they shoot goes through the bearer and through one another. */
@Mixin(Projectile.class)
public abstract class ProjectileMixin {
    @Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
    private void soberania$throughTheShadows(Entity target, CallbackInfoReturnable<Boolean> callback) {
        Entity shooter = ((Projectile) (Object) this).getOwner();
        if (shooter != null && Ghosts.pass(shooter, target)) callback.setReturnValue(false);
    }
}
