package io.github.felipebfranco.soberania.bridge.mixin;

import io.github.felipebfranco.soberania.bridge.compat.FreeLearning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Mortal Cultivation takes ten thousand of the maximum aura, and as much of the magicules, for its Neidan. */
@Pseudo
@Mixin(targets = "com.mortal_cultivation.ability.skill.extra.NeidanSkill", remap = false)
public abstract class LearnNeidanMixin {
    @ModifyConstant(method = "acquire", constant = @Constant(doubleValue = 10000.0), require = 0)
    private static double soberania$noAura(double price) {
        return FreeLearning.isOn() ? 0 : price;
    }
}
