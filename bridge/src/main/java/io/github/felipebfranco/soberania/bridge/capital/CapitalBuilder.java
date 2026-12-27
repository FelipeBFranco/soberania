package io.github.felipebfranco.soberania.bridge.capital;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.SoberaniaContent;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Puts the capital in the world: clears the lot, lays a foundation, smooths the edges, pastes the blocks and brings the people. */
final class CapitalBuilder {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    /** Width of the belt around the city where the land is reshaped to meet the streets. */
    static final int BELT = 24;
    private static final TicketType<ChunkPos> LAND = TicketType.create("soberania_capital", Comparator.comparingLong(ChunkPos::toLong));
    private static final int CLEAR_ABOVE = 48;
    private static final int MAX_FOUNDATION = 64;

    private final ServerLevel level;
    private final CapitalPlan plan;
    private final BlockPos origin;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    CapitalBuilder(ServerLevel level, CapitalPlan plan, BlockPos origin) {
        this.level = level;
        this.plan = plan;
        this.origin = origin;
    }

    void build() {
        long start = System.nanoTime();
        removeEntities();
        generateLand();
        shapeBelt();
        for (int x = 0; x < plan.width; x++) {
            for (int z = 0; z < plan.length; z++) column(x, z);
        }
        placeBlockEntities();
        CapitalData.of(level.getServer()).people().clear();
        int people = settle();
        SoberaniaBridge.LOG.info("Capital built at {} ({}x{}x{}, {} people) in {} ms", origin.toShortString(),
            plan.width, plan.height, plan.length, people, (System.nanoTime() - start) / 1_000_000);
    }

    private List<ChunkPos> land() {
        return ChunkPos.rangeClosed(new ChunkPos(origin.offset(-BELT, 0, -BELT)),
            new ChunkPos(origin.offset(plan.width + BELT, 0, plan.length + BELT))).toList();
    }

    /** Asks for all the land at once: chunk by chunk, seven of a server's eight cores would sit idle. */
    void requestLand() {
        for (ChunkPos chunk : land()) level.getChunkSource().addRegionTicket(LAND, chunk, 0, chunk);
    }

    /** Whether everything asked for has been generated. Never waits. */
    boolean landIsReady() {
        for (ChunkPos chunk : land()) if (level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null) return false;
        return true;
    }

    private void generateLand() {
        requestLand();
        List<ChunkPos> chunks = land();
        for (ChunkPos chunk : chunks) level.getChunk(chunk.x, chunk.z);
        for (ChunkPos chunk : chunks) level.getChunkSource().removeRegionTicket(LAND, chunk, 0, chunk);
    }

    /** Repasting must not leave old people, item frames or stray animals behind. Players stay. */
    private void removeEntities() {
        AABB box = new AABB(origin.getX(), origin.getY() - 4, origin.getZ(),
            origin.getX() + plan.width, origin.getY() + plan.height + 4, origin.getZ() + plan.length);
        for (Entity entity : level.getEntitiesOfClass(Entity.class, box, e -> !(e instanceof Player))) entity.discard();
    }

    private void column(int x, int z) {
        int worldX = origin.getX() + x;
        int worldZ = origin.getZ() + z;
        int top = Math.max(level.getHeight(Heightmap.Types.WORLD_SURFACE, worldX, worldZ), origin.getY() + plan.height);
        for (int y = top; y >= origin.getY() + plan.height; y--) set(worldX, y, worldZ, Blocks.AIR.defaultBlockState());
        for (int y = 0; y < plan.height; y++) set(worldX, origin.getY() + y, worldZ, plan.state(x, y, z));
        foundation(worldX, origin.getY() - 1, worldZ);
    }

    /** Fills downwards until solid ground, so that no street hangs over a cave mouth or water. */
    private void foundation(int x, int fromY, int z) {
        for (int y = fromY; y > fromY - MAX_FOUNDATION && y > level.getMinBuildHeight(); y--) {
            BlockState there = level.getBlockState(cursor.set(x, y, z));
            if (there.isSolidRender(level, cursor)) return;
            set(x, y, z, (y > fromY - 3 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
        }
    }

    private void shapeBelt() {
        int street = origin.getY() + plan.center.getY() - 1;
        for (int x = -BELT; x < plan.width + BELT; x++) {
            for (int z = -BELT; z < plan.length + BELT; z++) {
                int away = Math.max(Math.max(-x, x - plan.width + 1), Math.max(-z, z - plan.length + 1));
                if (away <= 0) continue;
                int worldX = origin.getX() + x;
                int worldZ = origin.getZ() + z;
                int land = level.getHeight(Heightmap.Types.OCEAN_FLOOR, worldX, worldZ) - 1;
                int wanted = Mth.floor(Mth.lerp(Mth.clamp((float) away / BELT, 0, 1), street, land) + 0.5F);
                BlockState skin = surface(level.getBlockState(cursor.set(worldX, land, worldZ)));
                int top = Math.max(level.getHeight(Heightmap.Types.WORLD_SURFACE, worldX, worldZ), wanted);
                // Near the wall everything above the slope goes, trees included; further out only what blocks the slope.
                int clearTo = away <= 6 ? Math.max(top, wanted + CLEAR_ABOVE) : Math.max(land, wanted);
                for (int y = clearTo; y > wanted; y--) set(worldX, y, worldZ, Blocks.AIR.defaultBlockState());
                if (wanted != land) {
                    set(worldX, wanted, worldZ, skin);
                    foundation(worldX, wanted - 1, worldZ);
                }
            }
        }
    }

    private static BlockState surface(BlockState land) {
        return land.isAir() || !land.getFluidState().isEmpty() || !land.is(net.minecraft.tags.BlockTags.DIRT) && !land.is(net.minecraft.tags.BlockTags.SAND)
            ? Blocks.GRASS_BLOCK.defaultBlockState() : land;
    }

    private void set(int x, int y, int z, BlockState state) {
        cursor.set(x, y, z);
        if (level.getBlockState(cursor) != state) level.setBlock(cursor, state, FLAGS, 0);
    }

    private void placeBlockEntities() {
        for (Map.Entry<BlockPos, CompoundTag> entry : plan.blockEntities.entrySet()) {
            BlockPos pos = origin.offset(entry.getKey());
            BlockEntity entity = level.getBlockEntity(pos);
            if (entity == null) continue;
            entity.loadWithComponents(entry.getValue(), level.registryAccess());
            entity.setChanged();
            level.sendBlockUpdated(pos, entity.getBlockState(), entity.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** The places of whoever the city still lacks. */
    List<BlockPos> vacant() {
        CapitalData data = CapitalData.of(level.getServer());
        return plan.npcs.stream().filter(spot -> !data.people().contains(spot.key())).map(spot -> origin.offset(spot.pos())).toList();
    }

    /** After a crash the land may remember somebody the list forgot: the game writes them at different moments. */
    private boolean isHome(CapitalPlan.NpcSpot spot) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("soberania", spot.id());
        return !level.getEntitiesOfClass(SoberaniaNpc.class, new AABB(origin.offset(spot.pos())).inflate(1.5), npc -> npc.npcId().equals(id)).isEmpty();
    }

    /** Brings whoever the plan has and the city still lacks. */
    int settle() {
        int count = 0;
        CapitalData data = CapitalData.of(level.getServer());
        BlockPos plaza = origin.offset(plan.center);
        for (CapitalPlan.NpcSpot spot : plan.npcs) {
            if (data.people().contains(spot.key())) continue;
            if (isHome(spot)) {
                data.people().add(spot.key());
                data.setDirty();
                continue;
            }
            SoberaniaNpc npc = SoberaniaContent.NPC.get().create(level);
            if (npc == null) continue;
            BlockPos pos = origin.offset(spot.pos());
            float facing = spot.yaw() != null ? spot.yaw() : (float) (Mth.atan2(plaza.getZ() - pos.getZ(), plaza.getX() - pos.getX()) * Mth.RAD_TO_DEG) - 90;
            npc.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, facing, 0);
            npc.setYHeadRot(facing);
            npc.setYBodyRot(facing);
            if (spot.yaw() != null) npc.standGuard(facing);
            npc.become(ResourceLocation.fromNamespaceAndPath("soberania", spot.id()));
            level.getChunk(pos);
            if (!level.addFreshEntity(npc)) continue;
            data.people().add(spot.key());
            data.setDirty();
            count++;
        }
        return count;
    }
}
