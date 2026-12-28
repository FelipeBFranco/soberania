package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.felipebfranco.soberania.bridge.adaptability.Place;
import io.github.felipebfranco.soberania.bridge.adaptability.Surroundings;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.PowderSnowBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Powder snow holds whoever is adapted to the cold, as it does with leather boots. */
@Mixin(PowderSnowBlock.class)
public abstract class PowderSnowBlockMixin {
    @ModifyReturnValue(method = "canEntityWalkOnPowderSnow", at = @At("RETURN"))
    private static boolean soberania$holds(boolean holds, Entity entity) {
        return holds || Surroundings.isAdapted(entity, Place.COLD);
    }
}
