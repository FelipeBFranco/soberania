package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.felipebfranco.soberania.bridge.compat.FreeLearning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Mysticism's own abilities charge soul energy, with no rule to turn it off. */
@Pseudo
@Mixin(targets = "io.github.Memoires.mysticism.handler.AttributeHandler", remap = false)
public abstract class LearnMysticismMixin {
    /** A hair under zero: it is refused to whoever does not have more than the price, and the difference is too small to count. */
    @ModifyExpressionValue(method = "lambda$init$1", at = @At(value = "INVOKE",
        target = "Lio/github/Memoires/mysticism/ability/MysticSkill;getAcquiringSoulEnergyCost(Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;)D"), require = 0)
    private static double soberania$noSoulEnergy(double price) {
        return FreeLearning.isOn() ? -Double.MIN_VALUE : price;
    }
}
