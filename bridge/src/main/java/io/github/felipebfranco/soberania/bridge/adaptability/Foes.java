package io.github.felipebfranco.soberania.bridge.adaptability;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.shadow.Shadow;
import io.github.manasmods.tensura.data.TensuraEntityTags;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.Tags;

/** How Adaptability looks at who is in front of the bearer: a boss is not learned, nor worth, the same as a chicken. */
public final class Foes {
    private Foes() {}

    /** By the common tag or Tensura's own list. A boss bar also tells one, but some mods have one ready in every small creature. */
    public static boolean isBoss(LivingEntity foe) {
        if (foe.getType().is(Tags.EntityTypes.BOSSES) || foe.getType().is(TensuraEntityTags.HERO_BOSS)) return true;
        return foe instanceof Mob mob && Shadow.isBoss(mob) && AbsorbRules.earnsBossBar(EnergyHelper.getBaseMaxEP(foe), foe.getAttributeBaseValue(Attributes.MAX_HEALTH));
    }

    /** Bosses and other players: their blows are learned slowly, and never stop hurting. */
    public static boolean isGreat(LivingEntity foe) {
        return foe instanceof Player || isBoss(foe);
    }

    static AbsorbRules.Weight weight(LivingEntity victim) {
        if (isBoss(victim)) return AbsorbRules.Weight.BOSS;
        boolean strong = EnergyHelper.getBaseMaxEP(victim) >= BridgeConfig.ABSORB_STRONG_EP.get()
            || victim.getAttributeBaseValue(Attributes.MAX_HEALTH) >= BridgeConfig.ABSORB_STRONG_LIFE.get();
        return strong ? AbsorbRules.Weight.STRONG : AbsorbRules.Weight.COMMON;
    }

    /** What this creature gives of itself, from 0 to more than 1. */
    static double part(LivingEntity victim, boolean mastered) {
        int percent = switch (weight(victim)) {
            case COMMON -> BridgeConfig.ABSORB_COMMON.get();
            case STRONG -> BridgeConfig.ABSORB_STRONG.get();
            case BOSS -> BridgeConfig.ABSORB_BOSS.get();
        };
        return AbsorbRules.part(percent / 100D, mastered);
    }
}
