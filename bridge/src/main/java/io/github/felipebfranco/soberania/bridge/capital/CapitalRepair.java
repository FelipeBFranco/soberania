package io.github.felipebfranco.soberania.bridge.capital;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Brings a city that is already standing up to date, once per world and version: swaps the few blocks that changed and lets the new people in.
 * Only a block still as the city was given is swapped; whatever somebody put there stays. The land is asked for in the background and the work is
 * spread over the ticks, so the server never stops for it. If it is cut short, the next start does it over: what is done is recognised.
 */
final class CapitalRepair {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final TicketType<ChunkPos> LAND = TicketType.create("soberania_conserto", Comparator.comparingLong(ChunkPos::toLong));
    private static final int PER_TICK = 8;
    /** Longest wait for the land, in ticks. */
    private static final int PATIENCE = 20 * 120;
    private static @Nullable CapitalRepair running;

    private final ServerLevel level;
    private final CapitalData data;
    private final CapitalBuilder builder;
    private final BlockPos origin;
    private final Deque<List<CapitalSwaps.Swap>> swaps = new ArrayDeque<>();
    private final Set<ChunkPos> land = new HashSet<>();
    private int waited;
    private int swapped;
    private int ready;
    private final List<BlockPos> kept = new ArrayList<>();

    private CapitalRepair(MinecraftServer server, CapitalBuilder builder) throws IOException {
        level = server.overworld();
        data = CapitalData.of(server);
        this.builder = builder;
        origin = data.origin();
        for (int number = data.repairs() + 1; number <= CapitalSwaps.LATEST; number++) swaps.addAll(CapitalSwaps.read(number, data.size(), server.registryAccess()));
        for (List<CapitalSwaps.Swap> group : swaps) for (CapitalSwaps.Swap swap : group) land.add(new ChunkPos(origin.offset(swap.pos())));
        for (BlockPos home : builder.vacant()) land.add(new ChunkPos(home));
    }

    /** {@code again} repeats it even if this world already had it. */
    static void start(MinecraftServer server, CapitalBuilder builder, boolean again) throws IOException {
        stop();
        if (again) CapitalData.of(server).repaired(0);
        CapitalRepair repair = new CapitalRepair(server, builder);
        for (ChunkPos chunk : repair.land) repair.level.getChunkSource().addRegionTicket(LAND, chunk, 0, chunk);
        running = repair;
    }

    static void stop() {
        if (running == null) return;
        running.letGo();
        running = null;
    }

    static void tick() {
        if (running == null) return;
        try {
            if (!running.work()) return;
        } catch (RuntimeException e) {
            // Better a city with a crooked door than a server that cannot start.
            SoberaniaBridge.LOG.error("The capital's repair stopped halfway, it is left for the next start", e);
        }
        stop();
    }

    private void letGo() {
        for (ChunkPos chunk : land) level.getChunkSource().removeRegionTicket(LAND, chunk, 0, chunk);
    }

    /** Whether there is nothing left to do. */
    private boolean work() {
        if (waited >= 0) {
            boolean late = ++waited > PATIENCE;
            if (!late && !landIsReady()) return false;
            if (late) {
                SoberaniaBridge.LOG.warn("Capital: the land did not come in time, the repair is left for the next start");
                return true;
            }
            waited = -1;
        }
        for (int i = 0; i < PER_TICK && !swaps.isEmpty(); i++) swap(swaps.poll());
        if (!swaps.isEmpty()) return false;
        int people = builder.settle();
        if (people > 0) SoberaniaBridge.LOG.info("{} new people moved into the capital", people);
        if (data.repairs() < CapitalSwaps.LATEST) {
            SoberaniaBridge.LOG.info("Capital repair {}: {} blocks swapped, {} already right, {} left as somebody made them {}", CapitalSwaps.LATEST, swapped, ready, kept.size(),
                kept.stream().limit(12).map(BlockPos::toShortString).toList());
            data.repaired(CapitalSwaps.LATEST);
        }
        return true;
    }

    private boolean landIsReady() {
        for (ChunkPos chunk : land) if (level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null || !level.areEntitiesLoaded(chunk.toLong())) return false;
        return true;
    }

    private void swap(List<CapitalSwaps.Swap> group) {
        List<CapitalSwaps.Swap> pending = new ArrayList<>();
        for (CapitalSwaps.Swap swap : group) {
            BlockPos pos = origin.offset(swap.pos());
            BlockState there = level.getBlockState(pos);
            if (CapitalSwaps.isStill(there, swap.to())) ready++;
            else if (CapitalSwaps.isStill(there, swap.from())) pending.add(swap);
            else kept.add(pos);
        }
        // Half a door is worse than a crooked one.
        if (group.size() > 1 && group.stream().anyMatch(swap -> kept.contains(origin.offset(swap.pos())))) {
            pending.forEach(swap -> kept.add(origin.offset(swap.pos())));
            return;
        }
        for (CapitalSwaps.Swap swap : pending) {
            level.setBlock(origin.offset(swap.pos()), swap.to(), FLAGS, 0);
            swapped++;
        }
    }
}
