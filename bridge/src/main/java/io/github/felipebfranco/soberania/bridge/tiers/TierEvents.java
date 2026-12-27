package io.github.felipebfranco.soberania.bridge.tiers;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** The one gift of the armor that no attribute gives. */
public final class TierEvents {
    private TierEvents() {}

    /** The fire of the world only. Fire that somebody throws, a boss or a spell, still hurts. */
    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!isWorldFire(event.getSource())) return;
        if (event.getEntity().getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof RoyalArmor armor && armor.metal.perks.elements()) {
            event.getEntity().clearFire();
            event.setCanceled(true);
        }
    }

    private static boolean isWorldFire(DamageSource source) {
        return source.is(DamageTypes.LAVA) || source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.ON_FIRE) || source.is(DamageTypes.HOT_FLOOR) || source.is(DamageTypes.CAMPFIRE);
    }
}
