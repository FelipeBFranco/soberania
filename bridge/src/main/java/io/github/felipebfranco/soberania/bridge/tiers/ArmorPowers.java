package io.github.felipebfranco.soberania.bridge.tiers;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.network.MetalPowerPayload;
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
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerFlyableFallEvent;
import net.neoforged.neoforge.event.level.ExplosionKnockbackEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The powers of a whole set, all of them on the server. Whoever has no set on costs four looks at the slots per tick. */
public final class ArmorPowers {
    /** What a player with a set on is doing right now. Nothing here needs to outlive the visit. */
    static final class Session {
        @Nullable RoyalMetal worn;
        Vec3 last;
        int dealtAt = -1, takenAt = -1;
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

    private ArmorPowers() {}

    static PowerState state(ServerPlayer player) {
        return player.getData(TierContent.POWERS);
    }

    // The set goes on and off.

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        RoyalMetal worn = player.isSpectator() || player.isDeadOrDying() ? null : RoyalSet.worn(player);
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) {
            if (worn == null) return;
            SESSIONS.put(player.getUUID(), session = new Session(player.position()));
        }
        if (session.worn != worn) change(player, session, worn);
        if (worn == null) {
            SESSIONS.remove(player.getUUID());
            return;
        }
        if (player.getRemainingFireTicks() > 0 && ArmorPower.FIRE.in(worn)) player.clearFire();
        if (ArmorPower.PISTONS.in(worn)) trample(player, session);
        session.last = player.position();
        surge(player, session);
    }

    private static void change(ServerPlayer player, Session session, @Nullable RoyalMetal worn) {
        RoyalMetal before = session.worn;
        session.worn = worn;
        gift(player, Attributes.BURNING_TIME, "fogo", ArmorPower.FIRE.in(worn) ? -1 : 0, Operation.ADD_MULTIPLIED_TOTAL);
        SurgeMeter meter = state(player).meter;
        // Another set starts from nothing. On the way in, whoever left in the middle of it goes on from there.
        if (before != null || ArmorPower.surgeOf(worn) == null) meter.empty();
        surgeGifts(player, meter.surge() > 0 ? ArmorPower.surgeOf(worn) : null);
        tell(player, session, true);
    }

    /** Leaves with the set, with the player, and never goes to the disk. */
    static void gift(ServerPlayer player, Holder<Attribute> attribute, String name, double amount, Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "metal_real.conjunto." + name);
        if (amount == 0) instance.removeModifier(id);
        else instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SESSIONS.remove(event.getEntity().getUUID());
    }

    /** The one who comes back has a body with none of the gifts. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        SESSIONS.remove(event.getEntity().getUUID());
        if (event.isWasDeath() && event.getEntity() instanceof ServerPlayer player) state(player).meter.empty();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SESSIONS.clear();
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
    }

    private static void gain(ServerPlayer player, double amount) {
        Session session = SESSIONS.get(player.getUUID());
        ArmorPower power = session == null ? null : ArmorPower.surgeOf(session.worn);
        if (power == null || !state(player).meter.gain(amount, ArmorConfig.CHARGE_LASTS.get() * 20)) return;
        state(player).meter.open(ArmorConfig.BOILER_SECONDS.get() * 20);
        surgeGifts(player, power);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1, 0.5F);
        player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(1), player.getZ(), 24, 0.4, 0.3, 0.4, 0.08);
        tell(player, session, true);
    }

    private static void surgeGifts(ServerPlayer player, @Nullable ArmorPower power) {
        gift(player, Attributes.ATTACK_DAMAGE, "caldeira_forca", power == null ? 0 : ArmorConfig.BOILER_STRENGTH.get(), Operation.ADD_MULTIPLIED_TOTAL);
        gift(player, Attributes.MOVEMENT_SPEED, "caldeira_velocidade", power == null ? 0 : ArmorConfig.BOILER_SPEED.get(), Operation.ADD_MULTIPLIED_BASE);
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
        RoyalMetal worn = wornBy(event.getEntity());
        if (worn == null) return;
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.IS_FIRE) && ArmorPower.FIRE.in(worn)) {
            event.setCanceled(true);
            return;
        }
        if (ArmorPower.EMBER.in(worn) && isCloseBlow(source) && !Sides.isFriend((ServerPlayer) event.getEntity(), source.getEntity())) {
            source.getEntity().igniteForSeconds(ArmorConfig.EMBER_SECONDS.get());
        }
    }

    private static boolean isCloseBlow(DamageSource source) {
        return source.getEntity() instanceof LivingEntity && source.getDirectEntity() == source.getEntity() && !source.is(DamageTypeTags.AVOIDS_GUARDIAN_THORNS);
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
        if (ArmorPower.STEADY.in(wornBy(event.getEntity()))) event.setCanceled(true);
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
        ours = true;
        try {
            return amount > 0 && foe.hurt(source, amount);
        } finally {
            ours = before;
        }
    }

    /** Bosses stay where they are, and whoever is heavy goes less far. */
    static void hurl(LivingEntity foe, Vec3 way, double strength, double up) {
        double light = Sides.isBoss(foe) ? 0 : 1 - foe.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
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
