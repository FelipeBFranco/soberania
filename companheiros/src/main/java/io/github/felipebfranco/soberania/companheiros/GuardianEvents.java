package io.github.felipebfranco.soberania.companheiros;

import io.github.felipebfranco.soberania.companheiros.entity.Guardian;
import io.github.felipebfranco.soberania.companheiros.entity.LightShield;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** The shield opens on the blow itself, so the first one is already softened. */
public final class GuardianEvents {
    private static final double REACH = 16;

    private GuardianEvents() {}

    /** Late, so that a blow another mod cancels does not spend the shield. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity body = event.getEntity();
        DamageSource source = event.getSource();
        if (body.level().isClientSide || event.getAmount() <= 0) return;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypeTags.BYPASSES_EFFECTS)) return;
        LightShield shield = LightShield.of(body);
        if (shield == null && body instanceof ServerPlayer owner && source.getEntity() != null && source.getEntity() != owner) shield = callGuardian(owner);
        if (shield == null) return;
        float through = shield.absorb(event.getAmount());
        if (through <= 0) event.setCanceled(true);
        else event.setAmount(through);
    }

    private static LightShield callGuardian(ServerPlayer owner) {
        for (Guardian guardian : owner.level().getEntitiesOfClass(Guardian.class, owner.getBoundingBox().inflate(REACH),
            each -> owner.getUUID().equals(each.getOwnerUUID()) && each.canShield())) {
            return guardian.raiseShield(owner);
        }
        return null;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LightShield.forgetAll();
    }
}
