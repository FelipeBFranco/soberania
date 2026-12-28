package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.felipebfranco.soberania.bridge.compat.FreeLearning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Michael's price is the same number as what it takes to deserve it, so the setting stays and only the charge goes. */
@Pseudo
@Mixin(targets = "com.github.wal_bos.moreskills.ability.skill.ultimate.MichaelAngelOfLocksSkill", remap = false)
public abstract class LearnMichaelMixin {
    @ModifyExpressionValue(method = "onLearnSkill", at = @At(value = "INVOKE", target = "Ljava/lang/Double;doubleValue()D"), require = 0)
    private double soberania$noDrain(double price) {
        return FreeLearning.isOn() ? 0 : price;
    }
}
