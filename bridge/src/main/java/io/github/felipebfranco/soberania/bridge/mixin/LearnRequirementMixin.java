package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.felipebfranco.soberania.bridge.compat.FreeLearning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * More Skills gives its strongest abilities by itself to whoever grew enough, and measures how much is enough by the price. With the price at
 * zero everybody would wake up with them, so it keeps measuring by the full one. Nothing is charged here.
 */
@Pseudo
@Mixin(targets = "com.github.wal_bos.moreskills.util.SkillObtainmentHelper", remap = false)
public abstract class LearnRequirementMixin {
    @ModifyExpressionValue(method = "hasAcquirementMagiculeCapacity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/GameRules;getInt(Lnet/minecraft/world/level/GameRules$Key;)I"), require = 0)
    private static int soberania$stillHasToDeserveIt(int percent) {
        return FreeLearning.isOn() ? 100 : percent;
    }
}
