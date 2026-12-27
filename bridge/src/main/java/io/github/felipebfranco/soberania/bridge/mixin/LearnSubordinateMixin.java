package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.felipebfranco.soberania.bridge.compat.FreeLearning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** A subordinate with few magicules was refused before anything was charged. */
@Pseudo
@Mixin(targets = "com.trbeyond.tensura_better_subs.entity.IExpandedSkillAcquisition", remap = false)
public interface LearnSubordinateMixin {
    @ModifyExpressionValue(method = "grantSkill(Lnet/minecraft/world/entity/LivingEntity;Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;Lnet/minecraft/network/chat/Component;)Z",
        at = @At(value = "INVOKE", target = "Lio/github/manasmods/tensura/ability/TensuraSkill;getAcquiringMagiculeCost(Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;)D"), require = 0)
    private static double soberania$noPrice(double price) {
        return FreeLearning.isOn() ? 0 : price;
    }
}
