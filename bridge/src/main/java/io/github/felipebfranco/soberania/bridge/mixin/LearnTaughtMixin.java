package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.felipebfranco.soberania.bridge.compat.FreeLearning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** A subordinate could only be taught what its maximum magicules were worth. Now anything, but for what has an endless price. */
@Pseudo
@Mixin(targets = "com.trbeyond.tensura_better_subs.network.c2s.SubordinateSkillGrantingPacket", remap = false)
public abstract class LearnTaughtMixin {
    @ModifyExpressionValue(method = "lambda$handle$0", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;getValue()D"), require = 0)
    private double soberania$anyoneCanBeTaught(double most) {
        return FreeLearning.isOn() ? Double.POSITIVE_INFINITY : most;
    }
}
