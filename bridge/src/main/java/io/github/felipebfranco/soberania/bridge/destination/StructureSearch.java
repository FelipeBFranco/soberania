package io.github.felipebfranco.soberania.bridge.destination;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;

/**
 * The game's own search for the nearest structure stops the server until it is done, seconds in a pack this size.
 * This one asks the same questions, nearest places first, a few milliseconds per tick.
 */
final class StructureSearch {
    /** How far from the start to look, in chunks. */
    private static final int REACH = 320;
    private static final int GAME_SEARCH_RINGS = 40;

    private final ServerLevel level;
    private final BlockPos from;
    private final ChunkPos center;
    private final Queue<Ring> rings = new PriorityQueue<>(Comparator.comparingInt(Ring::nearestChunk));
    private final Queue<Place> places = new ArrayDeque<>();
    private final Queue<Holder<Structure>> others = new ArrayDeque<>();
    private @Nullable BlockPos best;
    private double bestDistance = Double.MAX_VALUE;
    private long worked;

    /** Square of placement cells at the same distance from the centre. */
    private record Ring(RandomSpreadStructurePlacement placement, List<Holder<Structure>> structures, int radius) {
        int nearestChunk() {
            return Math.max(0, radius - 1) * placement.spacing();
        }
    }

    private record Place(ChunkPos chunk, Ring ring) {}

    StructureSearch(ServerLevel level, HolderSet<Structure> wanted, BlockPos from) {
        this.level = level;
        this.from = from;
        this.center = new ChunkPos(from);
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        Map<RandomSpreadStructurePlacement, List<Holder<Structure>>> spread = new LinkedHashMap<>();
        Set<Holder<Structure>> rest = new HashSet<>();
        for (Holder<Structure> structure : wanted) {
            for (StructurePlacement placement : state.getPlacementsForStructure(structure)) {
                if (placement instanceof RandomSpreadStructurePlacement random) spread.computeIfAbsent(random, p -> new ArrayList<>()).add(structure);
                else rest.add(structure);
            }
        }
        spread.forEach((placement, structures) -> rings.add(new Ring(placement, structures, 0)));
        others.addAll(rest);
    }

    /** Works for about {@code budget} nanoseconds. True when the answer is final. */
    boolean step(long budget) {
        long start = System.nanoTime();
        do {
            if (!places.isEmpty()) {
                check(places.poll());
            } else if (!rings.isEmpty() && rings.peek().nearestChunk() <= REACH && rings.peek().nearestChunk() * 16.0 <= bestDistance) {
                Ring ring = rings.poll();
                open(ring);
                rings.add(new Ring(ring.placement(), ring.structures(), ring.radius() + 1));
            } else if (!others.isEmpty()) {
                // Strongholds and the like sit in a list the game already keeps: its own search is quick for them.
                Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator()
                    .findNearestMapStructure(level, HolderSet.direct(others.poll()), from, GAME_SEARCH_RINGS, false);
                if (found != null) offer(found.getFirst());
            } else {
                worked += System.nanoTime() - start;
                return true;
            }
        } while (System.nanoTime() - start < budget);
        worked += System.nanoTime() - start;
        return false;
    }

    Optional<BlockPos> result() {
        return Optional.ofNullable(best);
    }

    long workedMillis() {
        return worked / 1_000_000;
    }

    private void open(Ring ring) {
        int spacing = ring.placement().spacing();
        long seed = level.getChunkSource().getGeneratorState().getLevelSeed();
        int radius = ring.radius();
        for (int x = -radius; x <= radius; x++) {
            boolean side = Math.abs(x) == radius;
            for (int z = -radius; z <= radius; z += side || radius == 0 ? 1 : 2 * radius) {
                places.add(new Place(ring.placement().getPotentialStructureChunk(seed, center.x + spacing * x, center.z + spacing * z), ring));
            }
        }
    }

    private void check(Place place) {
        StructurePlacement placement = place.ring().placement();
        StructureManager structures = level.structureManager();
        BlockPos pos = placement.getLocatePos(place.chunk());
        if (distance(pos) >= bestDistance) return;
        for (Holder<Structure> structure : place.ring().structures()) {
            StructureCheckResult result = structures.checkStructurePresence(place.chunk(), structure.value(), placement, false);
            if (result == StructureCheckResult.START_NOT_PRESENT) continue;
            if (result != StructureCheckResult.START_PRESENT) {
                ChunkAccess chunk = level.getChunk(place.chunk().x, place.chunk().z, ChunkStatus.STRUCTURE_STARTS);
                StructureStart start = structures.getStartForStructure(SectionPos.bottomOf(chunk), structure.value(), chunk);
                if (start == null || !start.isValid()) continue;
            }
            offer(pos);
            return;
        }
    }

    private void offer(BlockPos pos) {
        double distance = distance(pos);
        if (distance >= bestDistance) return;
        bestDistance = distance;
        best = pos;
    }

    private double distance(BlockPos pos) {
        return Math.hypot(pos.getX() - from.getX(), pos.getZ() - from.getZ());
    }
}
