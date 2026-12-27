package io.github.felipebfranco.soberania.bridge.tiers;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.network.MetalEffectPayload;
import io.github.felipebfranco.soberania.bridge.tiers.ArmorPowers.Session;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** What the Soberânio gives: the sky, strength to whoever is near, foes on their knees and one death refused. */
public final class CrownPowers {
    /** The game tells the clients of it, and by it they know who is on their knees. */
    public static final ResourceLocation KNEELS = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "metal_real.de_joelhos");
    private static final int AURA_AGAIN = 40, KNEEL_AGAIN = 5, KNEEL_LASTS = 12;
    /** Enough to come down from the top of the world. */
    private static final int SOFT_LANDING = 1200;

    /** Who is on their knees, and until when. */
    private static final Map<LivingEntity, Long> KNEELING = new HashMap<>();
    /** Who lost the sky on the way and did not touch the ground yet. */
    private static final Set<UUID> FALLING = new HashSet<>();

    private CrownPowers() {}

    static void clear() {
        KNEELING.clear();
        FALLING.clear();
    }

    static void tick(ServerPlayer player, Session session, boolean crowned) {
        if (player.tickCount % AURA_AGAIN == 0 && ArmorPower.AURA.in(session.worn)) aura(player, crowned);
        if (crowned && player.tickCount % KNEEL_AGAIN == 0) {
            double reach = ArmorConfig.KNEEL_REACH.get();
            for (LivingEntity foe : Sides.foesAround(player, player.getBoundingBox().inflate(reach))) if (foe instanceof Mob mob && foe.distanceToSqr(player) <= reach * reach && !Sides.isBoss(foe)) kneel(mob);
        }
        PowerState state = ArmorPowers.state(player);
        if (state.decreeReady > 0 && player.server.overworld().getGameTime() >= state.decreeReady) {
            state.decreeReady = 0;
            if (ArmorPower.DECREE.in(session.worn)) {
                player.displayClientMessage(Component.translatable("soberania.armadura.decreto.volta").withStyle(ChatFormatting.GOLD), true);
                player.playNotifySound(SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8F, 1.2F);
            }
        }
    }

    private static void aura(ServerPlayer player, boolean crowned) {
        for (LivingEntity friend : player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(ArmorConfig.AURA_REACH.get()), other -> other != player && !(other instanceof ArmorStand) && Sides.isFriend(player, other))) {
            friend.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, AURA_AGAIN * 2, crowned ? 1 : 0, true, false, true), player);
            friend.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, AURA_AGAIN * 2, 0, true, false, true), player);
        }
    }

    // On their knees.

    private static void kneel(Mob mob) {
        KNEELING.put(mob, mob.level().getGameTime() + KNEEL_LASTS);
        for (var attribute : List.of(Attributes.MOVEMENT_SPEED, Attributes.FLYING_SPEED, Attributes.JUMP_STRENGTH)) {
            AttributeInstance instance = mob.getAttribute(attribute);
            // Never saved: a server that stops halfway leaves nobody on their knees.
            if (instance != null && !instance.hasModifier(KNEELS)) instance.addTransientModifier(new AttributeModifier(KNEELS, -1, Operation.ADD_MULTIPLIED_TOTAL));
        }
        mob.setTarget(null);
        mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        mob.getNavigation().stop();
    }

    static boolean kneels(@Nullable Entity body) {
        return body instanceof LivingEntity && !KNEELING.isEmpty() && KNEELING.containsKey(body);
    }

    static void rise() {
        if (KNEELING.isEmpty()) return;
        for (Iterator<Map.Entry<LivingEntity, Long>> all = KNEELING.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<LivingEntity, Long> one = all.next();
            LivingEntity body = one.getKey();
            if (!body.isRemoved() && body.isAlive() && body.level().getGameTime() < one.getValue()) continue;
            for (var attribute : List.of(Attributes.MOVEMENT_SPEED, Attributes.FLYING_SPEED, Attributes.JUMP_STRENGTH)) {
                AttributeInstance instance = body.getAttribute(attribute);
                if (instance != null) instance.removeModifier(KNEELS);
            }
            all.remove();
        }
    }

    // The sky.

    /** Whoever loses it up there comes down slowly. */
    static void loseSky(ServerPlayer player) {
        if (player.mayFly() || player.isSpectator()) return;
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        if (player.onGround() || player.isInWater() || player.isPassenger() || player.isDeadOrDying()) return;
        player.resetFallDistance();
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SOFT_LANDING, 0, true, false, true));
        FALLING.add(player.getUUID());
    }

    static void fall(ServerPlayer player) {
        if (FALLING.isEmpty() || !player.onGround() && !player.isInWater() && !player.isPassenger() && !player.mayFly() || !FALLING.remove(player.getUUID())) return;
        MobEffectInstance slow = player.getEffect(MobEffects.SLOW_FALLING);
        if (slow != null && slow.isAmbient()) player.removeEffect(MobEffects.SLOW_FALLING);
        player.resetFallDistance();
    }

    // The decree.

    static boolean refuse(ServerPlayer player, Session session) {
        PowerState state = ArmorPowers.state(player);
        long now = player.server.overworld().getGameTime();
        if (state.decreeReady > now) return false;
        state.decreeReady = now + ArmorConfig.DECREE_REST.get() * 1200L;
        player.setHealth(player.getMaxHealth() * ArmorConfig.DECREE_LIFE.get().floatValue());
        player.clearFire();
        player.resetFallDistance();
        MetalEffectPayload.send(MetalEffectPayload.DECREE, session.worn.ordinal(), player, player.position());
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1, 0.7F);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, 1.4F);
        player.displayClientMessage(Component.translatable("soberania.armadura.decreto", ArmorConfig.DECREE_REST.get()).withStyle(ChatFormatting.GOLD), true);
        double radius = ArmorConfig.DECREE_RADIUS.get();
        for (LivingEntity foe : Sides.foesAround(player, player.getBoundingBox().inflate(radius))) {
            Vec3 way = foe.position().subtract(player.position()).multiply(1, 0, 1);
            if (way.length() > radius) continue;
            ArmorPowers.strike(player, foe, player.damageSources().indirectMagic(player, player), ArmorConfig.DECREE_DAMAGE.get().floatValue());
            ArmorPowers.hurl(foe, way.lengthSqr() < 0.0001 ? Vec3.ZERO : way.normalize(), 1.6, 0.6);
        }
        return true;
    }
}
