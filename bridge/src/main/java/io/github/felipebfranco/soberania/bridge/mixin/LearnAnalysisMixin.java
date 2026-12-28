package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.felipebfranco.soberania.bridge.compat.FreeLearning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** The Great Sage's analysis teaches: it takes its time, and nothing else. What it gives back when cancelled follows what it took. */
@Pseudo
@Mixin(targets = "dev.dedek.greatsage.server.AnalysisManager", remap = false)
public abstract class LearnAnalysisMixin {
    @ModifyExpressionValue(method = "start", at = @At(value = "INVOKE",
        target = "Lio/github/manasmods/tensura/ability/skill/Skill;getAcquiringMagiculeCost(Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;)D"), require = 0)
    private static double soberania$noPrice(double price) {
        return FreeLearning.isOn() ? 0 : price;
    }
}
