package io.github.felipebfranco.soberania.bridge.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets the proof of the shadows ask a projectile whom it can hit. */
@Mixin(Projectile.class)
public interface ProjectileReach {
    @Invoker("canHitEntity")
    boolean soberania$canHit(Entity target);
}
