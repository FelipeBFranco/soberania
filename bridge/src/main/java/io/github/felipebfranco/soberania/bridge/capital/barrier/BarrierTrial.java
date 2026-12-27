package io.github.felipebfranco.soberania.bridge.capital.barrier;

import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The barrier's test command: takes a creature to the wall by the hand and tells what became of it. */
final class BarrierTrial {
    enum Way { OUTSIDE, INSIDE, MINE }

    private static final TicketType<ChunkPos> LAND = TicketType.create("soberania_barreira", Comparator.comparingLong(ChunkPos::toLong), 200);
    private static final double START = 6, PACE = 0.3;
    /** How far past the wall before it counts as let in. Still short of the city's own wall. */
    private static final double THROUGH = 5;
    /** To get to the wall and through it. Coming apart takes the time it takes. */
    private static final int PATIENCE = 90;
    /** How far behind the wall the one that is shot at stands. */
    private static final double BEHIND = 1.2;
    private static final int MOST = 8;

    private static final List<Trial> TRIALS = new ArrayList<>();

    private static final class Trial {
        final CommandSourceStack who;
        final Entity body;
        /** The one who shot it, if it is an arrow. */
        @Nullable final Entity shooter;
        final Vec3 inwards;
        final boolean walks;
        final int burntBefore;
        /** The one it was shot at, and how fast. */
        LivingEntity target;
        float speed;
        int age;

        Trial(CommandSourceStack who, Entity body, @Nullable Entity shooter, Vec3 inwards, boolean walks) {
            this.who = who;
            this.body = body;
            this.shooter = shooter;
            this.inwards = inwards;
            this.walks = walks;
            burntBefore = Barrier.burnt(body.getType());
        }
    }

    private BarrierTrial() {}

    static void clear() {
        TRIALS.clear();
    }

    /** Null when it is on its way, or what went wrong. */
    @Nullable
    static String start(CommandSourceStack who, EntityType<?> type, Way way) {
        ServerLevel level = Barrier.level();
        BarrierBox walls = level == null ? null : Barrier.in(level);
        if (walls == null) return "A barreira não está de pé.";
        if (TRIALS.size() >= MOST) return "Já há testes demais andando. Espere um pouco.";
        ServerPlayer player = who.getPlayer();
        if (way == Way.MINE && player == null) return "Só um jogador pode ser dono da criatura.";
        if (!(type.create(level) instanceof LivingEntity creature)) return "Isso não é uma criatura.";
        BarrierBox.Contact gate = gate(who, walls);
        Vec3 inwards = inwards(gate.side());
        double from = way == Way.INSIDE ? 3 : -START - creature.getBbWidth() / 2;
        place(level, creature, new Vec3(gate.x(), 0, gate.z()).add(inwards.scale(from)));
        if (creature instanceof Mob mob) {
            EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null);
            mob.setPersistenceRequired();
        }
        if (!level.addFreshEntity(creature)) return "O jogo não deixou a criatura entrar no mundo.";
        if (way == Way.MINE) give(creature, player);
        TRIALS.add(new Trial(who, creature, null, inwards, way != Way.INSIDE));
        return null;
    }

    /**
     * A skeleton outside shoots at a cow right behind the wall.
     *
     * @param type what it shoots
     * @param speed in blocks per tick
     * @param orphan whether the skeleton is gone before the shot gets there
     */
    @Nullable
    static String shoot(CommandSourceStack who, EntityType<?> type, float speed, boolean orphan) {
        ServerLevel level = Barrier.level();
        BarrierBox walls = level == null ? null : Barrier.in(level);
        if (walls == null) return "A barreira não está de pé.";
        if (TRIALS.size() >= MOST) return "Já há testes demais andando. Espere um pouco.";
        if (!(type.create(level) instanceof Projectile shot)) return "Isso não é um disparo.";
        Mob skeleton = EntityType.SKELETON.create(level), cow = EntityType.COW.create(level);
        if (skeleton == null || cow == null) return "O jogo não fez o esqueleto ou a vaca.";
        BarrierBox.Contact gate = gate(who, walls);
        Vec3 inwards = inwards(gate.side()), wall = new Vec3(gate.x(), 0, gate.z());
        place(level, skeleton, wall.subtract(inwards.scale(START)));
        place(level, cow, wall.add(inwards.scale(BEHIND)));
        for (Mob mob : new Mob[] {skeleton, cow}) {
            mob.setNoAi(true);
            // With nobody near, the game takes the skeleton away at once, and its arrow is left without an owner.
            mob.setPersistenceRequired();
            if (!level.addFreshEntity(mob)) return "O jogo não deixou a criatura entrar no mundo.";
        }
        Vec3 from = skeleton.position().add(inwards).add(0, 1.4, 0), way = cow.position().add(0, cow.getBbHeight() / 2, 0).subtract(from);
        double ticks = way.length() / speed;
        shot.setOwner(skeleton);
        shot.setPos(from);
        // A little higher, for what it falls on the way.
        shot.shoot(way.x, way.y + shot.getGravity() * ticks * ticks / 2, way.z, speed, 0);
        if (!level.addFreshEntity(shot)) {
            skeleton.discard();
            cow.discard();
            return "O jogo não deixou o disparo entrar no mundo.";
        }
        if (orphan) skeleton.discard();
        Trial trial = new Trial(who, shot, skeleton, inwards, false);
        trial.target = cow;
        trial.speed = speed;
        TRIALS.add(trial);
        return null;
    }

    static void tick() {
        TRIALS.removeIf(BarrierTrial::isOver);
    }

    private static boolean isOver(Trial trial) {
        Entity body = trial.body;
        trial.age++;
        if (trial.shooter != null) return isShotOver(trial);
        if (Barrier.isVanishing(body)) return false;
        String name = body.getType().getDescription().getString();
        if (body.isRemoved()) {
            if (Barrier.burnt(body.getType()) == trial.burntBefore) {
                tell(trial, name + ": sumiu sozinha, antes de a barreira agir.", false);
                return true;
            }
            List<Entity> left = body.level().getEntities(body, body.getBoundingBox().inflate(6), other -> (other instanceof ItemEntity || other instanceof ExperienceOrb) && other.tickCount < 30);
            tell(trial, name + ": vaporizada em " + body.blockPosition().toShortString() + ", " + (left.isEmpty() ? "sem deixar nada." : "mas DEIXOU " + left.size() + " coisas no chão."), left.isEmpty());
            return true;
        }
        BarrierBox walls = Barrier.in(body.level());
        double gap = walls == null ? 0 : walls.gap(body.getX(), body.getZ());
        if (trial.walks && gap > -THROUGH) {
            place((ServerLevel) body.level(), body, body.position().add(trial.inwards.scale(PACE)));
            body.setDeltaMovement(Vec3.ZERO);
        }
        if (trial.age < PATIENCE) return false;
        tell(trial, name + ": passou, porque " + BarrierJudge.judge((LivingEntity) body, true).why + ".", true);
        body.discard();
        return true;
    }

    private static boolean isShotOver(Trial trial) {
        Entity body = trial.body;
        BarrierBox walls = Barrier.in(body.level());
        boolean hurt = trial.target.isRemoved() || trial.target.getHealth() < trial.target.getMaxHealth();
        boolean stopped = Barrier.lastShot == body, through = !stopped && walls != null && walls.contains(body.getX(), body.getZ());
        if (!stopped && !through && !hurt && !body.isRemoved() && trial.age < PATIENCE) return false;
        String what = body.getType().getDescription().getString() + " a " + trial.speed + " blocos por tique" + (trial.shooter.isRemoved() ? ", sem dono" : "") + ": ";
        BarrierBox.Contact at = Barrier.lastStop;
        String end = hurt ? "ACERTOU a vaca atrás da parede." : through ? "PASSOU pela barreira." : !stopped ? "não chegou à barreira."
            : String.format("apagou em %.2f %.2f %.2f, %s, sem tocar na vaca %.1f blocos atrás.", at.x(), at.y(), at.z(), Math.abs(walls == null ? 1 : walls.gap(at.x(), at.z())) < 0.01 ? "NA parede" : "FORA da parede", BEHIND);
        tell(trial, what + end, stopped && !hurt);
        trial.shooter.discard();
        trial.target.discard();
        if (!body.isRemoved()) body.discard();
        return true;
    }

    private static void tell(Trial trial, String text, boolean good) {
        if (good) trial.who.sendSuccess(() -> Component.literal(text), false);
        else trial.who.sendFailure(Component.literal(text));
    }

    /** The point of the wall closest to a player who is near it, or the middle of the south wall. */
    private static BarrierBox.Contact gate(CommandSourceStack who, BarrierBox walls) {
        Vec3 at = who.getPosition();
        if (who.getPlayer() != null && who.getLevel() == Barrier.level() && Math.abs(walls.gap(at.x, at.z)) < 48) return walls.nearestWall(at.x, at.y, at.z);
        return new BarrierBox.Contact((walls.minX() + walls.maxX()) / 2, 0, walls.maxZ(), BarrierBox.Side.SOUTH);
    }

    private static Vec3 inwards(BarrierBox.Side side) {
        return switch (side) {
            case NORTH -> new Vec3(0, 0, 1);
            case SOUTH -> new Vec3(0, 0, -1);
            case WEST -> new Vec3(1, 0, 0);
            default -> new Vec3(-1, 0, 0);
        };
    }

    /** On the ground of the column, with the land around kept in memory for a while. */
    private static void place(ServerLevel level, Entity body, Vec3 at) {
        BlockPos column = BlockPos.containing(at);
        ChunkPos chunk = new ChunkPos(column);
        level.getChunkSource().addRegionTicket(LAND, chunk, 3, chunk);
        level.getChunk(chunk.x, chunk.z);
        body.setPos(at.x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()), at.z);
    }

    private static void give(LivingEntity creature, ServerPlayer player) {
        if (creature instanceof TamableAnimal pet) pet.tame(player);
        IExistence existence = TensuraStorages.getExistenceFrom(creature);
        if (existence == null) return;
        existence.setPermanentOwner(player.getUUID());
        existence.markDirty();
    }
}
