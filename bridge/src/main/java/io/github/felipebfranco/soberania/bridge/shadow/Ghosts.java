package io.github.felipebfranco.soberania.bridge.shadow;

import io.github.felipebfranco.soberania.bridge.network.GhostsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who walks, aims and builds through a shadow as if it were not there: its bearer, the bearer's friends, and the other shadows on the same
 * side. For everybody else it is as solid as any creature. Each player's game moves its own player, so it has to know too.
 */
public final class Ghosts {
    /** What each player was last told: the shadows out that are air to that player. */
    private static final Map<UUID, Set<Integer>> TOLD = new HashMap<>();
    /** The same, for the player of this very game. Only touched by the client. */
    private static Set<Integer> mine = Set.of();

    private Ghosts() {}

    // The server.

    /** Sends only what changed. Called when a shadow comes or goes, and now and then, because teams change too. */
    static void tell(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Set<Integer> now = Legions.airTo(player.getUUID());
            Set<Integer> before = now.isEmpty() ? TOLD.remove(player.getUUID()) : TOLD.put(player.getUUID(), now);
            if (!now.equals(before == null ? Set.of() : before)) PacketDistributor.sendToPlayer(player, new GhostsPayload(now));
        }
    }

    static void forget(UUID player) {
        TOLD.remove(player);
    }

    static void clear() {
        TOLD.clear();
    }

    // This player's own game.

    public static void receive(Set<Integer> shadows) {
        mine = Set.copyOf(shadows);
    }

    /** Whether it is a shadow that is air to the player of this game. */
    public static boolean isMine(Entity entity) {
        return !mine.isEmpty() && mine.contains(whole(entity).getId());
    }

    public static boolean isAnyMine() {
        return !mine.isEmpty();
    }

    // Both.

    /** Asked for every pair that touches, so it has to give up early. */
    public static boolean pass(Entity one, @Nullable Entity other) {
        if (other == null || one == other) return false;
        if (one.level().isClientSide()) {
            if (mine.isEmpty()) return false;
            boolean first = isMine(one), second = isMine(other);
            return first && second || first && carriesMe(other) || second && carriesMe(one);
        }
        if (!Legions.isAnyOut()) return false;
        RaisedShadow first = Legions.raised(whole(one)), second = Legions.raised(whole(other));
        if (first == null && second == null) return false;
        if (first != null && second != null) return first.owner.equals(second.owner) || ShadowTies.areAllies(first.owner, second.owner);
        return first != null ? carriesFriend(first, other) : carriesFriend(second, one);
    }

    /** A piece of a big creature is the creature. */
    private static Entity whole(Entity entity) {
        return entity instanceof PartEntity<?> part ? part.getParent() : entity;
    }

    /** The player, or what the player rides. */
    private static boolean carriesMe(Entity entity) {
        if (entity instanceof Player player) return player.isLocalPlayer();
        for (Entity rider : entity.getPassengers()) if (carriesMe(rider)) return true;
        return false;
    }

    private static boolean carriesFriend(RaisedShadow shadow, Entity entity) {
        if (entity instanceof Player) {
            Set<Integer> air = TOLD.get(entity.getUUID());
            return air != null && air.contains(shadow.mob.getId());
        }
        for (Entity rider : entity.getPassengers()) if (carriesFriend(shadow, rider)) return true;
        return false;
    }

    /** Whether a block fits there for this player, when the only ones in the way are shadows that make room. */
    public static boolean leaveRoom(@Nullable Player player, Level level, BlockState state, BlockPos pos) {
        if (player == null || (level.isClientSide() ? mine.isEmpty() : !Legions.isAnyOut())) return false;
        VoxelShape shape = state.getCollisionShape(level, pos, CollisionContext.of(player));
        if (shape.isEmpty()) return true;
        VoxelShape there = shape.move(pos.getX(), pos.getY(), pos.getZ());
        for (Entity entity : level.getEntities((Entity) null, there.bounds())) {
            if (!entity.isRemoved() && entity.blocksBuilding && !pass(entity, player)
                && Shapes.joinIsNotEmpty(there, Shapes.create(entity.getBoundingBox()), BooleanOp.AND)) return false;
        }
        return true;
    }
}
