package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.felipebfranco.soberania.bridge.compat.FreeLearning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Kronairos drinks two million magicules when it is learned, whatever its settings say. */
@Pseudo
@Mixin(targets = "com.github.wal_bos.moreskills.ability.skill.ultimate.KronairosLordOfTheEndlessSkill", remap = false)
public abstract class LearnKronairosMixin {
    /** The first one is the question whether there is enough; the second is the price. */
    @ModifyConstant(method = "onLearnSkill", constant = @Constant(doubleValue = 2000000.0, ordinal = 1), require = 0)
    private double soberania$noDrain(double price) {
        return FreeLearning.isOn() ? 0 : price;
    }

    @ModifyReturnValue(method = "getLearningCostMultiplier", at = @At("RETURN"), require = 0)
    private float soberania$noTrainingPrice(float times) {
        return FreeLearning.isOn() ? 0 : times;
    }
}
