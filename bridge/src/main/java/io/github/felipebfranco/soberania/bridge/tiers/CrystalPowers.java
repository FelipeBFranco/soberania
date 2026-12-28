package io.github.felipebfranco.soberania.bridge.tiers;

import io.github.felipebfranco.soberania.bridge.network.MetalEffectPayload;
import io.github.felipebfranco.soberania.bridge.tiers.ArmorPowers.Session;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/** What the Velarita gives: sight in the dark, the shield, the step and the crystals that shoot by themselves. */
final class CrystalPowers {
    /** Longer than the last seconds of the effect, when the game makes it blink. */
    private static final int SIGHT = 420, SIGHT_AGAIN = 100;
    /** How long a crystal stands before it breaks. */
    private static final int STANDS = 20;
    /** For a blow that hits nothing the shield is not spent. */
    private static final float LEAST = 1;

    /** One left behind by a step. */
    record Crystal(ServerLevel level, Vec3 at, int breaksAt) {}

    private CrystalPowers() {}

    static void sight(ServerPlayer player, @Nullable RoyalMetal worn) {
        MobEffectInstance now = player.getEffect(MobEffects.NIGHT_VISION);
        if (ArmorPower.NIGHT.in(worn)) {
            if (now == null || now.isAmbient() && !now.isInfiniteDuration() && now.getDuration() < SIGHT - SIGHT_AGAIN) player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, SIGHT, 0, true, false, false));
        } else if (now != null && now.isAmbient() && !now.showIcon() && now.getDuration() <= SIGHT) player.removeEffect(MobEffects.NIGHT_VISION);
    }

    static void tick(ServerPlayer player, Session session) {
        if (player.tickCount % SIGHT_AGAIN == 0) sight(player, session.worn);
        PowerState state = ArmorPowers.state(player);
        if (state.shieldReady > 0 && player.server.overworld().getGameTime() >= state.shieldReady) {
            state.shieldReady = 0;
            if (ArmorPower.SHIELD.in(session.worn)) player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.4F);
        }
        if (!session.crystals.isEmpty() && session.crystals.getFirst().breaksAt <= player.tickCount) shatter(player, session, session.crystals.removeFirst());
    }

    /** One crystal, at whoever is closest and in sight. */
    static void shoot(ServerPlayer player, Session session) {
        double reach = ArmorConfig.SHOT_REACH.get();
        LivingEntity foe = Sides.foesAround(player, player.getBoundingBox().inflate(reach)).stream().filter(other -> other.distanceToSqr(player) <= reach * reach)
            .sorted(Comparator.comparingDouble(player::distanceToSqr)).filter(player::hasLineOfSight).findFirst().orElse(null);
        if (foe == null) return;
        MetalEffectPayload.send(MetalEffectPayload.SHOT, session.worn.ordinal(), player, foe.getBoundingBox().getCenter());
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.7F, 1.5F);
        ArmorPowers.strike(player, foe, player.damageSources().indirectMagic(player, player), (float) (ArmorConfig.SHOT_DAMAGE.get() * ArmorConfig.scale(session.worn)));
    }

    /** Whether the shield held this blow. */
    static boolean hold(ServerPlayer player, Session session, DamageSource source, float amount) {
        if (amount < LEAST || !(source.getEntity() instanceof LivingEntity author) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        // The game itself would not count it so soon after the last one.
        if (player.invulnerableTime > 10 && !source.is(DamageTypeTags.BYPASSES_COOLDOWN)) return false;
        PowerState state = ArmorPowers.state(player);
        if (state.shieldReady > 0 || Sides.isSpared(player, author)) return false;
        state.shieldReady = player.server.overworld().getGameTime() + ArmorConfig.SHIELD_REST.get() * 20L;
        MetalEffectPayload.send(MetalEffectPayload.SHIELD, session.worn.ordinal(), player, player.position());
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.4F, 0.8F);
        float damage = (float) (ArmorConfig.SHIELD_DAMAGE.get() * ArmorConfig.scale(session.worn));
        boolean answered = false;
        for (LivingEntity foe : Sides.foesAround(player, player.getBoundingBox().inflate(3, 1, 3))) {
            ArmorPowers.strike(player, foe, player.damageSources().indirectMagic(player, player), damage);
            answered |= foe == author;
        }
        if (!answered && Sides.isFoe(player, author)) ArmorPowers.strike(player, author, player.damageSources().indirectMagic(player, player), damage);
        return true;
    }

    /** Along the look, as far as nothing is in the way: it never goes through a wall. */
    static void step(ServerPlayer player, Session session) {
        if (session.stepAgain > player.tickCount || player.isPassenger() || player.isSleeping() || player.isSpectator()) return;
        Vec3 look = player.getLookAngle(), eye = player.getEyePosition();
        double reach = ArmorConfig.STEP_REACH.get();
        BlockHitResult wall = player.level().clip(new ClipContext(eye, eye.add(look.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) reach = wall.getLocation().distanceTo(eye) - player.getBbWidth() / 2;
        Vec3 spot = null;
        for (double far = reach; far >= 1.5 && spot == null; far -= 0.5) spot = room(player, player.position().add(look.scale(far)));
        if (spot == null) return;
        var ask = EventHooks.onEnderTeleport(player, spot.x, spot.y, spot.z);
        if (ask.isCanceled()) return;
        session.stepAgain = player.tickCount + ArmorConfig.STEP_REST.get() * 20;
        Vec3 left = player.position();
        session.crystals.add(new Crystal(player.serverLevel(), left, player.tickCount + STANDS));
        MetalEffectPayload.send(MetalEffectPayload.CRYSTAL, session.worn.ordinal(), player, left);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 1.3F);
        player.teleportTo(ask.getTargetX(), ask.getTargetY(), ask.getTargetZ());
        player.resetFallDistance();
        session.last = player.position();
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 1.2F, 1.2F);
    }

    /** The same place, or a little higher when the ground comes up to meet it. */
    @Nullable
    private static Vec3 room(ServerPlayer player, Vec3 at) {
        if (!player.level().isLoaded(net.minecraft.core.BlockPos.containing(at)) || !player.level().getWorldBorder().isWithinBounds(at.x, at.z)) return null;
        AABB body = player.getBoundingBox().move(at.subtract(player.position()));
        for (double up = 0; up <= 1.6; up += 0.2) if (player.level().noCollision(player, body.move(0, up, 0))) return at.add(0, up, 0);
        return null;
    }

    private static void shatter(ServerPlayer player, Session session, Crystal crystal) {
        if (crystal.level != player.serverLevel()) return;
        MetalEffectPayload.send(MetalEffectPayload.BURST, session.worn.ordinal(), player, crystal.at);
        crystal.level.playSound(null, crystal.at.x, crystal.at.y, crystal.at.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.6F, 0.6F);
        double radius = ArmorConfig.STEP_RADIUS.get();
        Vec3 middle = crystal.at.add(0, 1, 0);
        for (LivingEntity foe : Sides.foesAround(player, AABB.ofSize(middle, radius * 2, radius * 2, radius * 2))) {
            ArmorPowers.strike(player, foe, player.damageSources().indirectMagic(player, player), (float) (ArmorConfig.STEP_DAMAGE.get() * ArmorConfig.scale(session.worn)));
            Vec3 way = foe.position().subtract(crystal.at).multiply(1, 0, 1);
            ArmorPowers.hurl(foe, way.lengthSqr() < 0.0001 ? Vec3.ZERO : way.normalize(), 0.7, 0.35);
        }
    }
}
