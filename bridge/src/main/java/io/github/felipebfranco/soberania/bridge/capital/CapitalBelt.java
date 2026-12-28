package io.github.felipebfranco.soberania.bridge.capital;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.GrowingPlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The strip of land between the walls and the country around them: an even slope from the street to the ground just outside it, so that
 * whoever comes on foot walks in. The ground is the real one: tree tops and floating islands do not count.
 */
final class CapitalBelt {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final TicketType<ChunkPos> LAND = TicketType.create("soberania_arredores", Comparator.comparingLong(ChunkPos::toLong));
    static final int WIDTH = CapitalBuilder.BELT;
    /** Where the country is measured: the first blocks that the city leaves alone. */
    private static final int RIM = WIDTH + 1;
    /** Half of the window that evens the rim out, so that one hole or one boulder does not become a ditch or a ridge. */
    private static final int WINDOW = 3;
    /** Land this far above the street, with this much air under it, is an island in the sky. */
    private static final int SKY = 40;
    private static final int GAP = 16;
    private static final int MAX_FOUNDATION = 64;
    /** Columns this close to something built are left alone too. */
    private static final int RESPECT = 2;
    private static final long NANOS_PER_TICK = 5_000_000;
    private static final int PATIENCE = 20 * 120;
    /** What the country is made of. Anything else in the way was put there by somebody. */
    private static final TagKey<Block> COUNTRY = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("soberania_bridge", "terreno"));
    private static @Nullable CapitalBelt running;

    private final ServerLevel level;
    private final BlockPos origin;
    private final int width;
    private final int length;
    private final int street;
    private final Map<Long, Integer> rim = new HashMap<>();
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    // The work on a city that is already standing.
    private final List<int[]> columns = new ArrayList<>();
    private final Map<String, Integer> built = new HashMap<>();
    private Consumer<String> report = text -> {};
    private boolean onlyLook;
    private int waited;
    private int next;
    private int changed;
    private int kept;
    private long blocks;

    CapitalBelt(ServerLevel level, BlockPos origin, int width, int length, int street) {
        this.level = level;
        this.origin = origin;
        this.width = width;
        this.length = length;
        this.street = street;
    }

    /** For a city going up: everything in the strip gives way. */
    void shape() {
        measure();
        forEach((x, z) -> column(x, z, wanted(x, z)));
    }

    /** For a city already standing: a bit per tick, leaving alone whatever somebody built. {@code onlyLook} changes nothing and says what it would do. */
    static boolean start(MinecraftServer server, boolean onlyLook, Consumer<String> report) {
        CapitalData data = CapitalData.of(server);
        if (!data.isBuilt() || running != null) return false;
        CapitalBelt belt = new CapitalBelt(server.overworld(), data.origin(), data.size().getX(), data.size().getZ(), data.center().getY() - 1);
        belt.onlyLook = onlyLook;
        belt.report = report;
        for (ChunkPos chunk : belt.land()) belt.level.getChunkSource().addRegionTicket(LAND, chunk, 0, chunk);
        running = belt;
        return true;
    }

    static void stop() {
        if (running == null) return;
        for (ChunkPos chunk : running.land()) running.level.getChunkSource().removeRegionTicket(LAND, chunk, 0, chunk);
        running = null;
    }

    static void tick() {
        if (running == null) return;
        try {
            if (!running.work()) return;
        } catch (RuntimeException e) {
            SoberaniaBridge.LOG.error("The land around the capital was left halfway, asking for it again finishes it", e);
        }
        stop();
    }

    private boolean work() {
        if (columns.isEmpty()) {
            for (ChunkPos chunk : land()) {
                if (level.getChunkSource().getChunkNow(chunk.x, chunk.z) != null) continue;
                if (++waited < PATIENCE) return false;
                report.accept("O terreno em volta da capital não carregou a tempo. Nada foi mudado.");
                return true;
            }
            measure();
            choose();
        }
        // The ground goes away from under whoever stands there.
        for (ServerPlayer player : level.players()) if (away(player.getBlockX() - origin.getX(), player.getBlockZ() - origin.getZ()) <= WIDTH) player.resetFallDistance();
        long until = System.nanoTime() + NANOS_PER_TICK;
        while (!onlyLook && next < columns.size() && System.nanoTime() < until) {
            int[] spot = columns.get(next++);
            column(spot[0], spot[1], spot[2]);
        }
        if (!onlyLook && next < columns.size()) return false;
        String left = built.isEmpty() ? "" : " Ficaram como estão " + kept + ", por perto de: " + built.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(12).map(e -> e.getKey() + " (" + e.getValue() + ")").toList() + ".";
        String said = onlyLook ? "Arredores da capital: " + columns.size() + " colunas de terreno mudariam." + left
            : "Arredores da capital: " + changed + " colunas de terreno acertadas, " + blocks + " blocos." + left;
        SoberaniaBridge.LOG.info(said);
        report.accept(said);
        return true;
    }

    /** Finds the columns that are not yet as they should, and drops the ones with something built on or near them. */
    private void choose() {
        boolean[][] busy = new boolean[width + 2 * RIM + 1][length + 2 * RIM + 1];
        forEach((x, z) -> {
            String found = somethingBuilt(x, z, wanted(x, z));
            if (found == null) return;
            built.merge(found, 1, Integer::sum);
            for (int a = -RESPECT; a <= RESPECT; a++) for (int b = -RESPECT; b <= RESPECT; b++)
                busy[Mth.clamp(x + a + RIM, 0, busy.length - 1)][Mth.clamp(z + b + RIM, 0, busy[0].length - 1)] = true;
        });
        forEach((x, z) -> {
            int wanted = wanted(x, z);
            if (ground(x, z) == wanted && topOf(x, z) <= wanted + 1) return;
            if (busy[x + RIM][z + RIM]) kept++;
            else columns.add(new int[] {x, z, wanted});
        });
    }

    /** The first thing between the old and the new surface that nature does not make, or null. */
    private @Nullable String somethingBuilt(int x, int z, int wanted) {
        int worldX = origin.getX() + x, worldZ = origin.getZ() + z;
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, worldX, worldZ) - 1;
        for (int y = top; y > Math.min(top, wanted) - 4; y--) {
            BlockState there = level.getBlockState(cursor.set(worldX, y, worldZ));
            if (!isNatural(there)) return BuiltInRegistries.BLOCK.getKey(there.getBlock()).toString();
        }
        return null;
    }

    private static boolean isNatural(BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) return true;
        if (state.hasBlockEntity()) return false;
        if (state.is(BlockTags.LEAVES)) return !state.hasProperty(LeavesBlock.PERSISTENT) || !state.getValue(LeavesBlock.PERSISTENT);
        if (state.is(BlockTags.LOGS)) return !BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().contains("stripped");
        return state.canBeReplaced() || state.is(COUNTRY) || state.getBlock() instanceof BushBlock || state.getBlock() instanceof GrowingPlantBlock;
    }

    private void column(int x, int z, int wanted) {
        int worldX = origin.getX() + x, worldZ = origin.getZ() + z;
        BlockState skin = surface(level.getBlockState(cursor.set(worldX, ground(x, z), worldZ)));
        for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, worldX, worldZ); y > wanted; y--) set(worldX, y, worldZ, Blocks.AIR.defaultBlockState());
        set(worldX, wanted, worldZ, skin);
        for (int y = wanted - 1; y > wanted - 1 - MAX_FOUNDATION && y > level.getMinBuildHeight(); y--) {
            BlockState there = level.getBlockState(cursor.set(worldX, y, worldZ));
            if (there.isSolidRender(level, cursor) && !there.is(BlockTags.LOGS)) break;
            set(worldX, y, worldZ, (y > wanted - 4 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
        }
        changed++;
    }

    static BlockState surface(BlockState land) {
        return land.is(BlockTags.DIRT) && !land.is(Blocks.DIRT) || land.is(BlockTags.SAND) ? land : Blocks.GRASS_BLOCK.defaultBlockState();
    }

    private void set(int x, int y, int z, BlockState state) {
        cursor.set(x, y, z);
        if (level.getBlockState(cursor) == state) return;
        level.setBlock(cursor, state, FLAGS, 0);
        blocks++;
    }

    /** Distance to the city, as the strip counts it; 0 inside. */
    private int away(int x, int z) {
        return Math.max(0, Math.max(Math.max(-x, x - width + 1), Math.max(-z, z - length + 1)));
    }

    private int wanted(int x, int z) {
        int away = away(x, z);
        int nearX = Mth.clamp(x, 0, width - 1), nearZ = Mth.clamp(z, 0, length - 1);
        int rimX = nearX + Math.round((float) (x - nearX) * RIM / away), rimZ = nearZ + Math.round((float) (z - nearZ) * RIM / away);
        return Math.round(Mth.lerp((float) away / RIM, street, rim.get(ChunkPos.asLong(rimX, rimZ))));
    }

    private void measure() {
        List<int[]> around = new ArrayList<>();
        int right = width - 1 + RIM, bottom = length - 1 + RIM;
        for (int x = -RIM; x < right; x++) around.add(new int[] {x, -RIM});
        for (int z = -RIM; z < bottom; z++) around.add(new int[] {right, z});
        for (int x = right; x > -RIM; x--) around.add(new int[] {x, bottom});
        for (int z = bottom; z > -RIM; z--) around.add(new int[] {-RIM, z});
        int[] heights = around.stream().mapToInt(spot -> ground(spot[0], spot[1])).toArray();
        for (int i = 0; i < heights.length; i++) {
            int[] window = new int[2 * WINDOW + 1];
            for (int k = -WINDOW; k <= WINDOW; k++) window[k + WINDOW] = heights[Math.floorMod(i + k, heights.length)];
            Arrays.sort(window);
            rim.put(ChunkPos.asLong(around.get(i)[0], around.get(i)[1]), window[WINDOW]);
        }
    }

    /** Height of the block one walks on, or of the water: under trees, and under any island in the sky. */
    private int ground(int x, int z) {
        int worldX = origin.getX() + x, worldZ = origin.getZ() + z;
        int found = level.getMinBuildHeight();
        int open = GAP;
        for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, worldX, worldZ) - 1; y > level.getMinBuildHeight(); y--) {
            BlockState there = level.getBlockState(cursor.set(worldX, y, worldZ));
            boolean land = !there.getFluidState().isEmpty() || there.isSolidRender(level, cursor) && !there.is(BlockTags.LOGS) && !there.is(BlockTags.LEAVES);
            if (!land) {
                open++;
                continue;
            }
            if (open >= GAP || found == level.getMinBuildHeight()) found = y;
            if (found <= street + SKY) return found;
            open = 0;
        }
        return found;
    }

    private int topOf(int x, int z) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE, origin.getX() + x, origin.getZ() + z) - 1;
    }

    private interface Spot {
        void at(int x, int z);
    }

    private void forEach(Spot work) {
        for (int x = -WIDTH; x < width + WIDTH; x++) for (int z = -WIDTH; z < length + WIDTH; z++) if (away(x, z) > 0) work.at(x, z);
    }

    private List<ChunkPos> land() {
        return ChunkPos.rangeClosed(new ChunkPos(origin.offset(-RIM, 0, -RIM)), new ChunkPos(origin.offset(width + RIM, 0, length + RIM)))
            .filter(chunk -> !(chunk.getMinBlockX() >= origin.getX() && chunk.getMaxBlockX() < origin.getX() + width
                && chunk.getMinBlockZ() >= origin.getZ() && chunk.getMaxBlockZ() < origin.getZ() + length)).toList();
    }
}
