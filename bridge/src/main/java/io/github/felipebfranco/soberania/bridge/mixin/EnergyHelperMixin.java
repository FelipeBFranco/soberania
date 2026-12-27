package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.felipebfranco.soberania.bridge.adaptability.Absorption;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * What Adaptability absorbed is kept apart from the player's own energy, so this question would miss it: whether the player is strong
 * enough to evolve, for one. Whoever writes the answer back gives back only the player's own part.
 */
@Mixin(value = EnergyHelper.class, remap = false)
public abstract class EnergyHelperMixin {
    @ModifyReturnValue(method = "getBaseMaxEP", at = @At("RETURN"))
    private static double soberania$countAbsorbed(double energy, LivingEntity entity) {
        return energy + Absorption.absorbedEnergy(entity);
    }

    @ModifyVariable(method = "setBaseMaxEP", at = @At("HEAD"), argsOnly = true)
    private static double soberania$keepAbsorbedApart(double energy, LivingEntity entity) {
        double absorbed = Absorption.absorbedEnergy(entity);
        return absorbed > 0 ? Math.max(1, energy - absorbed) : energy;
    }
}
