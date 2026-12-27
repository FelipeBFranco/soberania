package io.github.felipebfranco.soberania.bridge.capital.barrier;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Everything the barrier hears from the game. */
public final class BarrierEvents {
    private BarrierEvents() {}

    // Who comes near.

    /** Walking, flying, digging, riding or teleporting, everybody who changes place changes section. */
    @SubscribeEvent
    public static void onSection(EntityEvent.EnteringSection event) {
        if (Barrier.in(event.getEntity().level()) != null) Barrier.watch(event.getEntity(), false);
    }

    /** Born, summoned, changed into something else or back from the disk. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (Barrier.in(event.getLevel()) == null) return;
        if (BarrierJudge.isShot(event.getEntity())) Barrier.fired(event.getEntity());
        Barrier.watch(event.getEntity(), true);
    }

    /** A fast shot can reach somebody behind the wall in the same move that takes it through. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onImpact(ProjectileImpactEvent event) {
        if (event.getProjectile().isRemoved() || !Barrier.intercept(event.getProjectile(), event.getRayTraceResult().getLocation())) return;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Barrier.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        BarrierTrial.clear();
        Barrier.clear();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Barrier.show(player);
    }

    // Nobody hostile is born inside.

    /** What somebody does on purpose still brings the creature, for the barrier to deal with. The rest never shows up. */
    private static boolean isNobodysDoing(MobSpawnType type) {
        return switch (type) {
            case NATURAL, CHUNK_GENERATION, SPAWNER, STRUCTURE, JOCKEY, REINFORCEMENT, PATROL, TRIAL_SPAWNER -> true;
            default -> false;
        };
    }

    /** Before the game bothers to make the creature. May come from the threads that generate the land. */
    @SubscribeEvent
    public static void onPlacement(MobSpawnEvent.SpawnPlacementCheck event) {
        BarrierBox walls = Barrier.in(event.getLevel().getLevel());
        if (walls != null && isNobodysDoing(event.getSpawnType()) && walls.contains(event.getPos().getX() + 0.5, event.getPos().getZ() + 0.5)
            && BarrierJudge.isHostileType(event.getEntityType())) event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
    }

    @SubscribeEvent
    public static void onSpawn(FinalizeSpawnEvent event) {
        BarrierBox walls = Barrier.in(event.getLevel().getLevel());
        if (walls != null && isNobodysDoing(event.getSpawnType()) && walls.contains(event.getX(), event.getZ())
            && BarrierJudge.isHostileByNature(event.getEntity())) event.setSpawnCancelled(true);
    }

    // One that is coming apart is no longer part of the world: it does not act, is not hurt and does not die.

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTurn(EntityTickEvent.Pre event) {
        if (!event.getEntity().level().isClientSide() && Barrier.isVanishing(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onInvulnerability(EntityInvulnerabilityCheckEvent event) {
        if (!event.getEntity().level().isClientSide() && Barrier.isVanishing(event.getEntity())) event.setInvulnerable(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide() && Barrier.isVanishing(event.getEntity())) event.setCanceled(true);
    }

    /** The rays, the roars and the long arms that need no projectile stop at the wall too. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHarm(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        BarrierBox walls = Barrier.in(victim.level());
        if (walls == null) return;
        Entity source = event.getSource().getEntity();
        if (Barrier.isVanishing(victim) || source != null && Barrier.isVanishing(source)) {
            event.setCanceled(true);
            return;
        }
        // Of a mod that does its own aiming, and says nothing before it hits.
        Entity shot = event.getSource().getDirectEntity();
        if (shot != null && BarrierJudge.isShot(shot) && shot.level() == victim.level() && walls.contains(victim.getX(), victim.getZ())
            && !walls.contains(shot.getX(), shot.getZ()) && BarrierJudge.isHostileShot(shot)) {
            event.setCanceled(true);
            return;
        }
        if (!(source instanceof LivingEntity attacker) || attacker instanceof Player || attacker == victim || attacker.level() != victim.level()
            || !walls.contains(victim.getX(), victim.getZ()) || walls.contains(attacker.getX(), attacker.getZ())) return;
        if (BarrierJudge.judge(attacker, true).malign) event.setCanceled(true);
    }
}
