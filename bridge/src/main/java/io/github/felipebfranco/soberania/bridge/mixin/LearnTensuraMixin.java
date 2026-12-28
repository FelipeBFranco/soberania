package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.felipebfranco.soberania.bridge.compat.FreeLearning;
import io.github.manasmods.tensura.handler.AbilityHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** With nothing to pay, whoever has no magicules at all can learn too: the original asks for more than the price, even when it is zero. */
@Mixin(value = AbilityHandler.class, remap = false)
public abstract class LearnTensuraMixin {
    @ModifyExpressionValue(method = "lambda$init$0", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;getValue()D", ordinal = 0), require = 0)
    private static double soberania$zeroIsEnough(double most) {
        return FreeLearning.isOn() ? Math.max(most, Double.MIN_VALUE) : most;
    }

    /** Has to apply: without it an ability with an endless price ruins the magicules of its owner. */
    @ModifyVariable(method = "lambda$init$0", at = @At("STORE"), ordinal = 0)
    private static double soberania$endlessIsStillEndless(double cost) {
        return FreeLearning.price(cost);
    }
}
