package io.github.felipebfranco.soberania.companheiros.entity;

import io.github.felipebfranco.soberania.companheiros.CompanionConfig;
import io.github.felipebfranco.soberania.companheiros.SoberaniaCompanheiros;
import io.github.felipebfranco.soberania.companheiros.fight.SunRules;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.ArmorHurtEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

/**
 * One blow of the Okami of the temple on one victim. It goes through the game as a whole, so that skills see how strong it is and take
 * their part; at the end, what armor, enchantments and effects took from the share of the victim's life is given back.
 */
public final class SunHit extends DamageSource {
    private static final DamageContainer.Reduction[] DEFENCES = {DamageContainer.Reduction.ARMOR, DamageContainer.Reduction.ENCHANTMENTS, DamageContainer.Reduction.MOB_EFFECTS};

    private float common;
    private float share;

    private SunHit(SunBoss boss, CompanionConfig.Blow blow, float common, float share) {
        super(boss.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, SoberaniaCompanheiros.id(blow.id))), boss);
        this.common = common;
        this.share = share;
    }

    /** False if nothing got to the victim. */
    static boolean land(SunBoss boss, LivingEntity victim, CompanionConfig.Blow blow, double common, double share) {
        if (victim instanceof Player) {
            Difficulty difficulty = victim.level().getDifficulty();
            if (difficulty == Difficulty.PEACEFUL) return false;
            if (difficulty == Difficulty.EASY) common = Math.min(common / 2 + 1, common);
            if (difficulty == Difficulty.HARD) common *= 1.5;
        }
        SunHit hit = new SunHit(boss, blow, (float) common, (float) share * victim.getMaxHealth());
        return hit.common + hit.share > 0 && victim.hurt(hit, hit.common + hit.share);
    }

    public static final class Events {
        private Events() {}

        /** A shield held up at the right time stops the common part and half of the other. */
        @SubscribeEvent
        public static void onBlock(LivingShieldBlockEvent event) {
            if (!event.getBlocked() || !(event.getDamageSource() instanceof SunHit hit)) return;
            float whole = event.getOriginalBlockedDamage(), through = whole * hit.share / (hit.common + hit.share) / 2;
            event.setBlockedDamage(whole - through);
            event.setShieldDamage(hit.common);
            if (hit.share > 0) hit.common = 0;
        }

        /** Armor wears out by the common part only: the share of a long life would break it in a few blows. */
        @SubscribeEvent
        public static void onArmorHurt(ArmorHurtEvent event) {
            if (!(event.getDamageSource() instanceof SunHit hit)) return;
            event.getArmorMap().forEach((slot, entry) -> {
                if (entry.newDamage > 0) event.setNewDamage(slot, Math.min(entry.newDamage, Mth.ceil(hit.common / 4)));
            });
        }

        /** Before whoever else changes the damage from here on, like the shadows that take half of it. */
        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public static void onDamage(LivingDamageEvent.Pre event) {
            if (!(event.getSource() instanceof SunHit hit)) return;
            float lowered = 0;
            for (DamageContainer.Reduction defence : DEFENCES) lowered += event.getContainer().getReduction(defence);
            event.setNewDamage((float) SunRules.landed(event.getNewDamage(), Math.max(0, lowered), hit.common, hit.share));
        }

        /** After everybody else: no blow kills alone who has all their life. */
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onLastDamage(LivingDamageEvent.Pre event) {
            if (!(event.getSource() instanceof SunHit) || !(event.getEntity() instanceof Player player)) return;
            event.setNewDamage(Math.min(event.getNewDamage(), CompanionConfig.BOSS_MOST_BLOW.get().floatValue() * player.getMaxHealth()));
        }
    }
}
