package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.felipebfranco.soberania.bridge.compat.FreeLearning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Whoever has Mysticism's Restricted pays in aura, by the same sum as {@link LearnTensuraMixin}. */
@Pseudo
@Mixin(targets = "io.github.Memoires.mysticism.handler.skill.RestrictedHandler", remap = false)
public abstract class LearnRestrictedMixin {
    @ModifyVariable(method = "lambda$init$3", at = @At("STORE"), ordinal = 0)
    private static double soberania$endlessIsStillEndless(double cost) {
        return FreeLearning.price(cost);
    }

    @ModifyExpressionValue(method = "lambda$init$3", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;getValue()D"), require = 0)
    private static double soberania$zeroIsEnough(double most) {
        return FreeLearning.isOn() ? Math.max(most, Double.MIN_VALUE) : most;
    }
}
