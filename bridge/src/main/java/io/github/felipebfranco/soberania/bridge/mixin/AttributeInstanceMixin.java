package io.github.felipebfranco.soberania.bridge.mixin;

import io.github.felipebfranco.soberania.bridge.compat.SoundEnergy;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The maximum of magicules and aura lives here. Endless may be on purpose in other attributes; not a number never is. */
@Mixin(AttributeInstance.class)
public abstract class AttributeInstanceMixin {
    @Shadow private double baseValue;

    @ModifyVariable(method = "setBaseValue", at = @At("HEAD"), argsOnly = true)
    private double soberania$soundBase(double value) {
        return Double.isNaN(value) ? SoundEnergy.orElse(value, baseValue, "the base of an attribute") : value;
    }
}
