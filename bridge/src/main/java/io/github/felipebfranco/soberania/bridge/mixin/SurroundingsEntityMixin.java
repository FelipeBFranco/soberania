package io.github.felipebfranco.soberania.bridge.mixin;

import io.github.felipebfranco.soberania.bridge.adaptability.Place;
import io.github.felipebfranco.soberania.bridge.adaptability.Surroundings;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lava, fire and what holds: they leave alone a player whose Adaptability knows them. */
@Mixin(Entity.class)
public abstract class SurroundingsEntityMixin {
    @Inject(method = "lavaHurt", at = @At("HEAD"), cancellable = true)
    private void soberania$lavaIsKnown(CallbackInfo callback) {
        if (Surroundings.isAdapted((Entity) (Object) this, Place.LAVA)) callback.cancel();
    }

    @Inject(method = "igniteForTicks", at = @At("HEAD"), cancellable = true)
    private void soberania$fireIsKnown(int ticks, CallbackInfo callback) {
        if (Surroundings.isAdapted((Entity) (Object) this, Place.LAVA)) callback.cancel();
    }

    @Inject(method = "makeStuckInBlock", at = @At("HEAD"), cancellable = true)
    private void soberania$slipsThrough(BlockState state, Vec3 slowdown, CallbackInfo callback) {
        if (Surroundings.slipsThrough((Entity) (Object) this, state)) callback.cancel();
    }
}
