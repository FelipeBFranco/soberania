package io.github.felipebfranco.soberania.bridge.tiers;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.network.MetalPowerPayload;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerFlyableFallEvent;
import net.neoforged.neoforge.event.level.ExplosionKnockbackEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The powers of a whole set, all of them on the server. Whoever has no set on costs four looks at the slots per tick. */
public final class ArmorPowers {
    /** What a player with a set on is doing right now. Nothing here needs to outlive the visit. */
    static final class Session {
        @Nullable RoyalMetal worn;
        Vec3 last;
        int dealtAt = -1, takenAt = -1, castAt = -1;
        int stepAgain;
        /** Which reading of the config its gifts came from. */
        int gifted;
        final List<CrystalPowers.Crystal> crystals = new ArrayList<>();
        /** What was run over, and when it may be again. */
        final Int2IntOpenHashMap trampled = new Int2IntOpenHashMap();
        int toldCharge, toldSurge;

        Session(Vec3 at) {
            last = at;
        }
    }

    /** Slower than this, in blocks per tick, a run is only a walk. */
    private static final double RUN = 0.18;
    private static final int TRAMPLE_AGAIN = 15;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    /** The blow in course is a power's own: it fills no gauge and calls no other power. */
    private static boolean ours;
    /** Goes up each time the config is read again, so that a switch turned off takes its gift away at once. */
    private static volatile int configs;

    private ArmorPowers() {}

    static PowerState state(ServerPlayer player) {
        return player.getData(TierContent.POWERS);
    }

    // The set goes on and off.

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        // Who is dying keeps what the gauge had for the next life.
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isDeadOrDying()) return;
        RoyalMetal worn = player.isSpectator() ? null : RoyalSet.worn(player);
        Session session = SESSIONS.get(player.getUUID());
        CrownPowers.fall(player);
        if (session == null) {
            if (worn == null) return;
            SESSIONS.put(player.getUUID(), session = new Session(player.position()));
        }
        if (session.worn != worn) change(player, session, worn);
        else if (session.gifted != configs) gifts(player, session);
        if (worn == null) {
            SESSIONS.remove(player.getUUID());
            return;
        }
        if (player.getRemainingFireTicks() > 0 && ArmorPower.FIRE.in(worn)) player.clearFire();
        if (ArmorPower.PISTONS.in(worn)) trample(player, session);
        session.last = player.position();
        if (worn.compareTo(RoyalMetal.VELARITA) >= 0) CrystalPowers.tick(player, session);
        surge(player, session);
        if (worn == RoyalMetal.SOBERANIO) CrownPowers.tick(player, session, isSurging(player, session, ArmorPower.CORONATION));
    }

    private static void change(ServerPlayer player, Session session, @Nullable RoyalMetal worn) {
        RoyalMetal before = session.worn;
        session.worn = worn;
        if (worn == null) session.crystals.clear();
        SurgeMeter meter = state(player).meter;
        // Another set starts from nothing. On the way in, whoever left in the middle of it goes on from there.
        if (before != null || ArmorPower.surgeOf(worn) == null) meter.empty();
        gifts(player, session);
        tell(player, session, true);
    }

    private static void gifts(ServerPlayer player, Session session) {
        RoyalMetal worn = session.worn;
        session.gifted = configs;
        gift(player, Attributes.BURNING_TIME, "fogo", ArmorPower.FIRE.in(worn) ? -1 : 0, Operation.ADD_MULTIPLIED_TOTAL);
        CrystalPowers.sight(player, worn);
        boolean flew = has(player, NeoForgeMod.CREATIVE_FLIGHT, "voo"), flies = ArmorPower.FLIGHT.in(worn);
        gift(player, NeoForgeMod.CREATIVE_FLIGHT, "voo", flies ? 1 : 0, Operation.ADD_VALUE);
        if (flew && !flies) CrownPowers.loseSky(player);
        surgeGifts(player, state(player).meter.surge() > 0 ? ArmorPower.surgeOf(worn) : null);
    }

    /** On the mod's own bus. */
    public static void onConfig(ModConfigEvent.Reloading event) {
        if (event.getConfig().getModId().equals(SoberaniaBridge.MOD_ID)) configs++;
    }

    /** Leaves with the set, with the player, and never goes to the disk. */
    static void gift(ServerPlayer player, Holder<Attribute> attribute, String name, double amount, Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        if (amount == 0) instance.removeModifier(gift(name));
        else instance.addOrUpdateTransientModifier(new AttributeModifier(gift(name), amount, operation));
    }

    private static boolean has(ServerPlayer player, Holder<Attribute> attribute, String name) {
        AttributeInstance instance = player.getAttribute(attribute);
        return instance != null && instance.hasModifier(gift(name));
    }

    private static ResourceLocation gift(String name) {
        return ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "metal_real.conjunto." + name);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SESSIONS.remove(event.getEntity().getUUID());
    }

    /** The one who comes back has a body with none of the gifts. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        SESSIONS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SESSIONS.clear();
        CrownPowers.clear();
    }

    @Nullable
    private static RoyalMetal wornBy(Entity entity) {
        if (!(entity instanceof ServerPlayer) || SESSIONS.isEmpty()) return null;
        Session session = SESSIONS.get(entity.getUUID());
        return session == null ? null : session.worn;
    }

    // The special state.

    private static void surge(ServerPlayer player, Session session) {
        SurgeMeter meter = state(player).meter;
        if (meter.tick()) {
            surgeGifts(player, null);
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 0.6F);
            tell(player, session, true);
        }
        if (player.tickCount % 4 == 0) tell(player, session, false);
        if (meter.surge() > 0 && meter.surge() % ArmorConfig.SHOT_TICKS.get() == 0 && isSurging(player, session, ArmorPower.RESONANCE)) CrystalPowers.shoot(player, session);
    }

    private static void gain(ServerPlayer player, double amount) {
        Session session = SESSIONS.get(player.getUUID());
        ArmorPower power = session == null ? null : ArmorPower.surgeOf(session.worn);
        if (power == null || !state(player).meter.gain(amount, ArmorConfig.CHARGE_LASTS.get() * 20)) return;
        state(player).meter.open(20 * (power == ArmorPower.CORONATION ? ArmorConfig.CROWN_SECONDS : power == ArmorPower.RESONANCE ? ArmorConfig.RESONANCE_SECONDS : ArmorConfig.BOILER_SECONDS).get());
        surgeGifts(player, power);
        switch (power) {
            case CORONATION -> {
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.6F, 0.8F);
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.2F, 0.8F);
            }
            case RESONANCE -> player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2, 0.7F);
            default -> {
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1, 0.5F);
                player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(1), player.getZ(), 24, 0.4, 0.3, 0.4, 0.08);
            }
        }
        tell(player, session, true);
    }

    /** The state of a metal also does what those of the metals below it do, as long as each one is on. */
    private static void surgeGifts(ServerPlayer player, @Nullable ArmorPower power) {
        boolean boiler = power != null && ArmorPower.BOILER.isOn(), resonance = power != null && power.compareTo(ArmorPower.RESONANCE) >= 0 && ArmorPower.RESONANCE.isOn();
        gift(player, Attributes.ATTACK_DAMAGE, "caldeira_forca", power == ArmorPower.CORONATION ? ArmorConfig.CROWN_STRENGTH.get() : boiler ? ArmorConfig.BOILER_STRENGTH.get() : 0, Operation.ADD_MULTIPLIED_TOTAL);
        gift(player, Attributes.MOVEMENT_SPEED, "caldeira_velocidade", boiler ? ArmorConfig.BOILER_SPEED.get() : 0, Operation.ADD_MULTIPLIED_BASE);
        gift(player, TensuraAttributes.MAGIC_COST_MULTIPLIER, "ressonancia_custo", resonance ? ArmorConfig.MAGIC_COST.get() - 1 : 0, Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static boolean isSurging(ServerPlayer player, @Nullable Session session, ArmorPower power) {
        if (session == null || !power.in(session.worn) || state(player).meter.surge() <= 0) return false;
        ArmorPower open = ArmorPower.surgeOf(session.worn);
        return open != null && open.compareTo(power) >= 0;
    }

    /** What part of the cost of a spell this player pays now. */
    public static double magicCost(ServerPlayer player) {
        return isSurging(player, SESSIONS.get(player.getUUID()), ArmorPower.RESONANCE) ? ArmorConfig.MAGIC_COST.get() : 1;
    }

    /** A spell went out. One that goes on and on counts twice a second. */
    static void cast(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || !ArmorPower.RESONANCE.in(session.worn) || player.tickCount - session.castAt < 10 && player.tickCount >= session.castAt) return;
        session.castAt = player.tickCount;
        gain(player, ArmorConfig.CHARGE_CAST.get());
    }

    public static void step(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session != null && ArmorPower.STEP.in(session.worn)) CrystalPowers.step(player, session);
    }

    @SubscribeEvent
    public static void onBreathe(LivingBreatheEvent event) {
        if (!event.canBreathe() && ArmorPower.WATER.in(wornBy(event.getEntity()))) event.setCanBreathe(true);
    }

    private static void tell(ServerPlayer player, Session session, boolean everyone) {
        SurgeMeter meter = state(player).meter;
        int charge = Mth.floor(meter.charge());
        if (!everyone && charge == session.toldCharge) return;
        session.toldCharge = charge;
        MetalPowerPayload payload = new MetalPowerPayload(player.getId(), session.worn == null || ArmorPower.surgeOf(session.worn) == null ? -1 : session.worn.ordinal(), charge, meter.surge());
        if (everyone) PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload);
        else PacketDistributor.sendToPlayer(player, payload);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        RoyalMetal worn = wornBy(event.getTarget());
        if (worn == null || !(event.getEntity() instanceof ServerPlayer watcher) || !(event.getTarget() instanceof ServerPlayer player)) return;
        int left = state(player).meter.surge();
        if (left > 0) PacketDistributor.sendToPlayer(watcher, new MetalPowerPayload(player.getId(), worn.ordinal(), 0, left));
    }

    // Blows.

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (CrownPowers.kneels(event.getSource().getEntity())) {
            event.setCanceled(true);
            return;
        }
        if (SESSIONS.isEmpty()) return;
        if (!ours && event.getSource().getEntity() instanceof ServerPlayer author && isSurging(author, SESSIONS.get(author.getUUID()), ArmorPower.RESONANCE) && MagicLink.isMagic(event.getSource())) {
            event.setAmount((float) (event.getAmount() * (1 + ArmorConfig.MAGIC_POWER.get())));
        }
        RoyalMetal worn = wornBy(event.getEntity());
        if (worn == null) return;
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.IS_FIRE) && ArmorPower.FIRE.in(worn)) {
            event.setCanceled(true);
            return;
        }
        if (ArmorPower.EMBER.in(worn) && isCloseBlow(source) && !Sides.isSpared((ServerPlayer) event.getEntity(), source.getEntity())) {
            source.getEntity().igniteForSeconds(ArmorConfig.EMBER_SECONDS.get());
        }
        if (ArmorPower.SHIELD.in(worn) && event.getEntity() instanceof ServerPlayer player && CrystalPowers.hold(player, SESSIONS.get(player.getUUID()), source, event.getAmount())) event.setCanceled(true);
        else if (event.getEntity() instanceof ServerPlayer player && isSurging(player, SESSIONS.get(player.getUUID()), ArmorPower.CORONATION) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setAmount((float) (event.getAmount() * (1 - ArmorConfig.CROWN_GUARD.get())));
        }
    }

    private static boolean isCloseBlow(DamageSource source) {
        return source.getEntity() instanceof LivingEntity && source.getDirectEntity() == source.getEntity() && !source.is(DamageTypeTags.AVOIDS_GUARDIAN_THORNS);
    }

    /** On the knees nobody picks a fight. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null && CrownPowers.kneels(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        CrownPowers.rise();
    }

    /** Before anybody else hears of the death. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (ArmorPower.DECREE.in(wornBy(event.getEntity())) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && event.getEntity() instanceof ServerPlayer player
            && CrownPowers.refuse(player, SESSIONS.get(player.getUUID()))) event.setCanceled(true);
    }

    /** After everybody had a say about how much it is. */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (ours || SESSIONS.isEmpty() || event.getNewDamage() <= 0) return;
        Entity author = event.getSource().getEntity();
        LivingEntity victim = event.getEntity();
        if (author == null || author == victim) return;
        // One gain per tick: a sweep or an area spell counts as one blow.
        if (wornBy(victim) != null) {
            ServerPlayer player = (ServerPlayer) victim;
            Session session = SESSIONS.get(player.getUUID());
            if (session.takenAt != player.tickCount && !Sides.isFriend(player, author)) {
                session.takenAt = player.tickCount;
                gain(player, ArmorConfig.CHARGE_TAKEN.get());
            }
        }
        if (wornBy(author) != null && !(victim instanceof ArmorStand)) {
            ServerPlayer player = (ServerPlayer) author;
            Session session = SESSIONS.get(player.getUUID());
            if (session.dealtAt != player.tickCount && !Sides.isFriend(player, victim)) {
                session.dealtAt = player.tickCount;
                gain(player, ArmorConfig.CHARGE_DEALT.get());
            }
        }
    }

    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        // Whoever kneels or is held by crystals stays put, no matter who strikes.
        if (CrownPowers.kneels(event.getEntity()) || MetalEffect.isHeld(event.getEntity()) || ArmorPower.STEADY.in(wornBy(event.getEntity()))) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExplosionKnockBack(ExplosionKnockbackEvent event) {
        if (ArmorPower.STEADY.in(wornBy(event.getAffectedEntity()))) event.setKnockbackVelocity(Vec3.ZERO);
    }

    static boolean isOwnBlow() {
        return ours;
    }

    /** A blow of a power, in the name of the player, that answers to the armor and the limits of whoever takes it. */
    static boolean strike(ServerPlayer player, LivingEntity foe, DamageSource source, float amount) {
        boolean before = ours;
        // It neither waits for the rest the foe has after each blow nor gives it one: the sword of the player goes on as if it were not there.
        int rest = foe.invulnerableTime;
        foe.invulnerableTime = 0;
        ours = true;
        try {
            return amount > 0 && foe.hurt(source, amount);
        } finally {
            ours = before;
            foe.invulnerableTime = rest;
        }
    }

    /** Bosses and whoever is held stay where they are, and whoever is heavy goes less far. */
    static void hurl(LivingEntity foe, Vec3 way, double strength, double up) {
        double light = Sides.isBoss(foe) || MetalEffect.isHeld(foe) ? 0 : 1 - foe.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (light <= 0) return;
        foe.setDeltaMovement(way.x * strength * light, up * light, way.z * strength * light);
        foe.hurtMarked = true;
    }

    // The pistons.

    private static void trample(ServerPlayer player, Session session) {
        if (!player.isSprinting() || player.isPassenger() || player.isFallFlying() || player.getAbilities().flying) return;
        Vec3 way = player.position().subtract(session.last).multiply(1, 0, 1);
        double speed = way.length();
        // Faster than any run, it was a teleport.
        if (speed < RUN || speed > 4) return;
        way = way.scale(1 / speed);
        AABB ahead = player.getBoundingBox().inflate(0.45, 0, 0.45).expandTowards(way.scale(0.8));
        int now = player.tickCount;
        for (LivingEntity foe : player.serverLevel().getEntitiesOfClass(LivingEntity.class, ahead, other -> other != player && session.trampled.getOrDefault(other.getId(), 0) <= now)) {
            session.trampled.put(foe.getId(), now + TRAMPLE_AGAIN);
            if (!Sides.isFoe(player, foe)) continue;
            strike(player, foe, player.damageSources().playerAttack(player), (float) (ArmorConfig.TRAMPLE_DAMAGE.get() * ArmorConfig.scale(session.worn)));
            Vec3 aside = foe.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            hurl(foe, way.scale(2).add(aside).normalize(), ArmorConfig.TRAMPLE_THROW.get(), 0.45);
            player.serverLevel().playSound(null, foe.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 1, 0.7F);
            player.serverLevel().sendParticles(ParticleTypes.CLOUD, foe.getX(), foe.getY(0.4), foe.getZ(), 6, 0.2, 0.2, 0.2, 0.05);
        }
        if (session.trampled.size() > 64) session.trampled.values().removeIf(again -> again <= now);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onFall(LivingFallEvent event) {
        if (!ArmorPower.PISTONS.in(wornBy(event.getEntity()))) return;
        land((ServerPlayer) event.getEntity(), event.getDistance());
        event.setCanceled(true);
    }

    /** Whoever can fly takes no harm from a fall, and lands with the same strength. */
    @SubscribeEvent
    public static void onFlyableFall(PlayerFlyableFallEvent event) {
        if (ArmorPower.PISTONS.in(wornBy(event.getEntity())) && !event.getEntity().getAbilities().flying) land((ServerPlayer) event.getEntity(), event.getDistance());
    }

    private static void land(ServerPlayer player, float fall) {
        if (fall < ArmorConfig.SHOCK_FALL.get() || player.isInWater()) return;
        RoyalMetal worn = wornBy(player);
        double most = ArmorConfig.SHOCK_RADIUS.get(), radius = Math.min(most, 2.5 + fall * 0.2);
        float damage = (float) (Math.min(ArmorConfig.SHOCK_MOST.get(), fall * ArmorConfig.SHOCK_PER_BLOCK.get()) * ArmorConfig.scale(worn));
        ServerLevel level = player.serverLevel();
        for (LivingEntity foe : Sides.foesAround(player, player.getBoundingBox().inflate(radius, 1.5, radius))) {
            Vec3 way = foe.position().subtract(player.position()).multiply(1, 0, 1);
            double far = way.length();
            if (far > radius) continue;
            strike(player, foe, player.damageSources().playerAttack(player), (float) (damage * (1 - 0.5 * far / radius)));
            hurl(foe, far < 0.01 ? Vec3.ZERO : way.scale(1 / far), 0.9, 0.55);
        }
        BlockState ground = level.getBlockState(player.getOnPos());
        if (ground.getRenderShape() != RenderShape.INVISIBLE) {
            for (int i = 0; i < 24; i++) {
                float turn = i * Mth.TWO_PI / 24;
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), player.getX() + Mth.cos(turn) * radius * 0.6, player.getY() + 0.1, player.getZ() + Mth.sin(turn) * radius * 0.6,
                    3, 0.3, 0.05, 0.3, 0.15);
            }
        }
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.1, player.getZ(), 20, radius * 0.3, 0.05, radius * 0.3, 0.06);
        level.playSound(null, player.blockPosition(), fall > 12 ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 1, 0.9F);
    }
}
