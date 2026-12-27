package io.github.felipebfranco.soberania.bridge.capital.barrier;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.entity.mobs.AbstractEntityMinecoloniesRaider;
import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.capital.CapitalData;
import io.github.felipebfranco.soberania.bridge.network.BarrierAreaPayload;
import io.github.felipebfranco.soberania.bridge.network.BarrierTouchPayload;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The barrier around the capital, on the server. It never searches the world: a creature is noted down when it joins the world or changes
 * section near the walls, and only those few have their place looked at on each tick.
 */
public final class Barrier {
    /** Creatures up to this far from a wall, on both sides, are followed tick by tick. At least a section, or one could slip through. */
    static final double BAND = 24;
    /** What has just come into the world has this long to be given an owner. Whoever summons or tames only says so afterwards. */
    private static final int GRACE = 10;
    /** How often one that is in because of a player is looked at again. */
    private static final int GUEST_CHECK = 100;
    /** More than these at the same time go without a show. */
    private static final int MOST_SHOWS = 24;
    /** With nobody this near there is no show to give. */
    static final double SEEN_FROM = 72;
    /** A creature this wide or more touches the wall before its middle gets there, but no more than this. */
    private static final double MOST_HALF_WIDTH = 4;
    /** The shots fired up to this far from a wall have their owner looked at while there still is one. */
    private static final double SHOT_RANGE = 160;
    /** Further than this from the wall, it did not walk in: it appeared inside. */
    private static final double LEAP = 8;

    /** Somebody near a wall, and where it was on the last tick. */
    private static final class Watched {
        double x, y, z;
        boolean wasIn;
        /** Judged since it came in, and let be. */
        boolean settled;
        /** In because of a player. */
        boolean guest;
        /** Not to be judged before this. */
        int judgeAt;
        /** Of a shot: the last owner it was seen with. */
        @Nullable Entity shooter;
    }

    /** One that is coming apart. It does nothing more in the world. */
    private record Vanishing(LivingEntity body, int until) {}

    private record Caught(Entity who, BarrierBox.Contact contact) {}

    /** Read from the threads that generate the land too. */
    @Nullable private static volatile BarrierBox box;
    @Nullable private static volatile ServerLevel level;
    private static int clock;
    private static final Map<Entity, Watched> WATCHED = new HashMap<>();
    private static final Map<Entity, Vanishing> VANISHING = new HashMap<>();
    static final Map<ResourceLocation, Integer> BURNT = new HashMap<>();
    static int shotsStopped;
    /** The last shot that was stopped, and where, for the test command. */
    @Nullable static Entity lastShot;
    @Nullable static BarrierBox.Contact lastStop;

    private Barrier() {}

    // Where it is.

    /** The walls in this level, or null when it has none. */
    @Nullable
    static BarrierBox in(Level where) {
        return where == level ? box : null;
    }

    @Nullable
    static ServerLevel level() {
        return box == null ? null : level;
    }

    static int watched() {
        return WATCHED.size();
    }

    static int vanishing() {
        return VANISHING.size();
    }

    static int burnt(EntityType<?> type) {
        return BURNT.getOrDefault(BuiltInRegistries.ENTITY_TYPE.getKey(type), 0);
    }

    static void clear() {
        box = null;
        level = null;
        WATCHED.clear();
        VANISHING.clear();
        BURNT.clear();
        shotsStopped = 0;
        lastShot = null;
        lastStop = null;
        Masters.clear();
    }

    /** Follows the city and the settings: up when both say so, moved when either does. */
    private static void raise(MinecraftServer server) {
        CapitalData city = CapitalData.of(server);
        BoundingBox area = BridgeConfig.BARRIER.get() && city.isBuilt() ? city.area(BridgeConfig.BARRIER_GAP.get()) : null;
        BarrierBox now = area == null ? null : new BarrierBox(area.minX(), area.minZ(), area.maxX() + 1.0, area.maxZ() + 1.0);
        if (Objects.equals(now, box)) return;
        level = server.overworld();
        box = now;
        WATCHED.clear();
        server.getPlayerList().getPlayers().forEach(Barrier::show);
        if (now == null) {
            SoberaniaBridge.LOG.info("The capital's barrier is down");
            return;
        }
        // Only this once: whoever was already here when it went up.
        for (Entity entity : level.getAllEntities()) watch(entity, true);
        SoberaniaBridge.LOG.info("The capital's barrier is up, from {} {} to {} {}", (int) now.minX(), (int) now.minZ(), (int) now.maxX(), (int) now.maxZ());
    }

    /** Tells a player's game where the walls are. */
    static void show(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new BarrierAreaPayload(box));
    }

    // Who is near it.

    /** @param fresh whether it has just come into the world, and not walked here */
    static void watch(Entity entity, boolean fresh) {
        BarrierBox walls = in(entity.level());
        if (walls == null || !BarrierJudge.isCreature(entity) && !BarrierJudge.isShot(entity) || WATCHED.containsKey(entity) || VANISHING.containsKey(entity)) return;
        if (!walls.reachesChunk(SectionPos.blockToSectionCoord(entity.getX()), SectionPos.blockToSectionCoord(entity.getZ()), BAND)) return;
        Watched seen = new Watched();
        seen.x = fresh ? entity.getX() : entity.xo;
        seen.y = fresh ? entity.getY() : entity.yo;
        seen.z = fresh ? entity.getZ() : entity.zo;
        seen.wasIn = walls.contains(seen.x, seen.z);
        seen.judgeAt = fresh && BarrierJudge.isCreature(entity) ? clock + GRACE : clock;
        WATCHED.put(entity, seen);
    }

    /** A shot that has just been fired, near or not so near: it may get here after whoever fired it is gone. */
    static void fired(Entity shot) {
        BarrierBox walls = in(shot.level());
        if (walls != null && walls.gap(shot.getX(), shot.getZ()) <= SHOT_RANGE) BarrierJudge.isHostileShot(shot);
    }

    /**
     * A shot about to hit something, which happens halfway through its move and before anybody looks at where it is.
     *
     * @return whether the wall was in the way, and the shot is no more
     */
    static boolean intercept(Entity shot, Vec3 hit) {
        BarrierBox walls = in(shot.level());
        if (walls == null) return false;
        BarrierBox.Contact contact = walls.crossing(shot.getX(), shot.getY(), shot.getZ(), hit.x, hit.y, hit.z);
        if (contact == null || !BarrierJudge.isHostileShot(shot)) return false;
        stop(shot, contact);
        return true;
    }

    static void tick(MinecraftServer server) {
        clock++;
        if (clock % 20 == 1) raise(server);
        finishVanishing();
        if (box != null && !WATCHED.isEmpty()) lookAround(box);
        // Last, or it would see where things got to before the barrier did.
        BarrierTrial.tick();
    }

    private static void lookAround(BarrierBox walls) {
        List<Caught> caught = new ArrayList<>();
        for (Iterator<Map.Entry<Entity, Watched>> each = WATCHED.entrySet().iterator(); each.hasNext(); ) {
            Map.Entry<Entity, Watched> entry = each.next();
            if (!follow(walls, entry.getKey(), entry.getValue(), caught)) each.remove();
        }
        // Outside of the loop: taking them away moves others, and that is noted down too.
        for (Caught one : caught) {
            if (one.who.isRemoved()) continue;
            if (one.who instanceof LivingEntity creature) vaporize(creature, one.contact);
            else stop(one.who, one.contact);
        }
    }

    /** Whether it is still worth following. */
    private static boolean follow(BarrierBox walls, Entity entity, Watched seen, List<Caught> caught) {
        if (entity.isRemoved() || entity.level() != level) return false;
        // One that something else kept from joining the world after all.
        if (clock >= seen.judgeAt && !entity.isAddedToLevel()) return false;
        if (!(entity instanceof LivingEntity)) return followShot(walls, entity, seen, caught);
        double gap = walls.gap(entity.getX(), entity.getZ());
        if (gap > BAND + 16) return false;
        double half = Math.min(MOST_HALF_WIDTH, entity.getBbWidth() / 2);
        boolean isIn = gap <= half, comingIn = isIn && !seen.wasIn;
        // Out and back in: asked again, and right away.
        if (comingIn && seen.settled) {
            seen.settled = false;
            seen.judgeAt = clock;
        }
        if (isIn && (!seen.settled || seen.guest) && clock >= seen.judgeAt) {
            LivingEntity creature = (LivingEntity) entity;
            // One already dying was beaten by somebody, who keeps what it leaves.
            MalignRule.Verdict verdict = creature.isDeadOrDying() ? MalignRule.Verdict.PEACEFUL : BarrierJudge.judge(creature, comingIn);
            if (verdict.malign) {
                caught.add(new Caught(entity, touch(walls, entity, seen, half)));
                return false;
            }
            seen.guest = verdict.isGuest();
            seen.judgeAt = clock + GUEST_CHECK;
            seen.settled = true;
        }
        // Until it can be judged it has not come in, wherever it is.
        if (isIn && !seen.settled) return true;
        seen.x = entity.getX();
        seen.y = entity.getY();
        seen.z = entity.getZ();
        seen.wasIn = isIn;
        // Deep inside, with nothing to fear from it: the next section it enters brings it back.
        return gap > -BAND || seen.guest;
    }

    /** A shot is judged by the whole way it made since the last tick. A fast one is outside in one and deep inside, or out again, in the next. */
    private static boolean followShot(BarrierBox walls, Entity shot, Watched seen, List<Caught> caught) {
        Entity owner = ((TraceableEntity) shot).getOwner();
        if (owner != null && owner != seen.shooter) {
            seen.shooter = owner;
            BarrierJudge.isHostileShot(shot);
        }
        BarrierBox.Contact contact = walls.pierced(seen.x, seen.y, seen.z, shot.getX(), shot.getY(), shot.getZ());
        if (contact != null) {
            if (BarrierJudge.isHostileShot(shot)) caught.add(new Caught(shot, contact));
            // What was let in is not asked again.
            return false;
        }
        seen.x = shot.getX();
        seen.y = shot.getY();
        seen.z = shot.getZ();
        return walls.gap(seen.x, seen.z) <= BAND + 16;
    }

    private static BarrierBox.Contact touch(BarrierBox walls, Entity entity, Watched seen, double half) {
        BarrierBox.Contact contact = walls.contact(seen.x, seen.y, seen.z, entity.getX(), entity.getY(), entity.getZ(), half + 1.5);
        double leapt = Math.hypot(contact.x() - entity.getX(), contact.z() - entity.getZ());
        return leapt <= LEAP + half ? contact : new BarrierBox.Contact(entity.getX(), entity.getY(), entity.getZ(), BarrierBox.Side.NONE);
    }

    // What happens to those who touch it.

    static boolean isVanishing(Entity entity) {
        return !VANISHING.isEmpty() && VANISHING.containsKey(entity);
    }

    private static void vaporize(LivingEntity creature, BarrierBox.Contact contact) {
        LivingEntity whole = BarrierJudge.whole(creature);
        if (whole != creature) burn(whole, new BarrierBox.Contact(whole.getX(), whole.getY(), whole.getZ(), BarrierBox.Side.NONE));
        burn(creature, contact);
        BURNT.merge(BuiltInRegistries.ENTITY_TYPE.getKey(whole.getType()), 1, Integer::sum);
    }

    private static void burn(LivingEntity creature, BarrierBox.Contact contact) {
        if (creature.isRemoved() || VANISHING.containsKey(creature)) return;
        // Whoever rode it, or carried it, stays.
        creature.ejectPassengers();
        creature.stopRiding();
        creature.setDeltaMovement(Vec3.ZERO);
        if (creature instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        if (VANISHING.size() >= MOST_SHOWS || !tell(creature, contact)) {
            remove(creature);
            return;
        }
        VANISHING.put(creature, new Vanishing(creature, clock + BarrierTouchPayload.LASTS));
    }

    private static void stop(Entity shot, BarrierBox.Contact contact) {
        shotsStopped++;
        lastShot = shot;
        lastStop = contact;
        tell(shot, contact);
        remove(shot);
    }

    /** Whether there was anybody to see it. */
    private static boolean tell(Entity entity, BarrierBox.Contact contact) {
        if (!BridgeConfig.BARRIER_EFFECTS.get()) return false;
        BarrierTouchPayload payload = null;
        for (ServerPlayer player : Objects.requireNonNull(level).players()) {
            if (player.distanceToSqr(entity) > SEEN_FROM * SEEN_FROM) continue;
            if (payload == null) payload = BarrierTouchPayload.of(entity, contact);
            PacketDistributor.sendToPlayer(player, payload);
        }
        return payload != null;
    }

    private static void finishVanishing() {
        if (VANISHING.isEmpty()) return;
        for (Vanishing one : List.copyOf(VANISHING.values())) {
            if (one.body.isRemoved()) VANISHING.remove(one.body);
            else if (clock >= one.until) {
                remove(one.body);
                VANISHING.remove(one.body);
            }
        }
    }

    /**
     * Taken out, not killed: no loot, experience, EP or credit for anyone, no slimes out of a slime, no second form of a boss. What counts
     * its own creatures (a gateway, a ritual) takes it for a failure, not for a victory.
     */
    private static void remove(Entity entity) {
        if (entity instanceof AbstractEntityMinecoloniesRaider raider) dismiss(raider);
        entity.discard();
        // Some bosses refuse to go.
        if (!entity.isRemoved()) entity.setRemoved(Entity.RemovalReason.DISCARDED);
    }

    /** A raid replaces the raiders that are lost, but not those that fell. Without this they would keep coming out of nowhere to the end of the night. */
    private static void dismiss(AbstractEntityMinecoloniesRaider raider) {
        IColony colony = raider.getColony();
        if (colony == null) return;
        try {
            CompoundTag saved = new CompoundTag();
            raider.addAdditionalSaveData(saved);
            colony.getEventManager().onEntityDeath(raider, saved.getInt("mc_event_id"));
        } catch (RuntimeException e) {
            SoberaniaBridge.LOG.warn("The raid of {} was not told that a raider met the barrier", colony.getName(), e);
        }
    }
}
