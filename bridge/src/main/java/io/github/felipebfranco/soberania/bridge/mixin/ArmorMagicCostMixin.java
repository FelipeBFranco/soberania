package io.github.felipebfranco.soberania.bridge.mixin;

import io.github.felipebfranco.soberania.bridge.tiers.ArmorPowers;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.TensuraSkill;
import io.github.manasmods.tensura.ability.magic.Magic;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Mysticism answers for the cost of every spell before Tensura does, and forgets the attribute that makes magic cheaper: here Resonance reaches
 * the cost before it. Without Mysticism the attribute is enough, and this does nothing.
 */
@Mixin(value = TensuraSkill.class, priority = 900)
public class ArmorMagicCostMixin {
    @ModifyVariable(method = "isOutOfEnergy(Lnet/minecraft/world/entity/LivingEntity;Lio/github/manasmods/manascore/skill/api/ManasSkillInstance;IF)Z",
        at = @At("HEAD"), argsOnly = true)
    private float soberania$resonance(float part, LivingEntity caster, ManasSkillInstance instance, int mode) {
        if (!((Object) this instanceof Magic) || !(caster instanceof ServerPlayer player) || !ModList.get().isLoaded("mysticism")) return part;
        return (float) (part * ArmorPowers.magicCost(player));
    }
}
