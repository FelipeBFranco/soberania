package io.github.felipebfranco.soberania.bridge.nations;

import com.minecolonies.api.IMinecoloniesAPI;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.SoberaniaContent;
import io.github.felipebfranco.soberania.bridge.capital.CapitalSite;
import io.github.felipebfranco.soberania.bridge.nations.core.Nation;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.Map;

/**
 * The border post of each nation: a small camp with its colors, somebody to talk to and a counter. It is put up where the nation
 * lives on the map, the first time a player comes close, and whatever happens to its blocks it is never built twice.
 */
final class Posts {
    static final ResourceLocation KEEPER = ResourceLocation.fromNamespaceAndPath("soberania", "guarda_do_posto");
    private static final int COMES_CLOSE = 160;
    private static final int RADIUS = 9;
    private static final int CLEAR_ABOVE = 14;
    private static final int DEEPEST = 12;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    /** What a people builds with. */
    private record Style(Block log, Block planks, Block fence, Block gate, Block stairs, Block ground) {}

    private static final Style VALLEY = new Style(Blocks.OAK_LOG, Blocks.OAK_PLANKS, Blocks.OAK_FENCE, Blocks.OAK_FENCE_GATE, Blocks.OAK_STAIRS, Blocks.DIRT_PATH);
    private static final Map<String, Style> STYLES = Map.of(
        "soberania:norte", new Style(Blocks.SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_FENCE_GATE, Blocks.SPRUCE_STAIRS, Blocks.COARSE_DIRT),
        "soberania:areia", new Style(Blocks.ACACIA_LOG, Blocks.ACACIA_PLANKS, Blocks.ACACIA_FENCE, Blocks.ACACIA_FENCE_GATE, Blocks.ACACIA_STAIRS, Blocks.SMOOTH_SANDSTONE),
        "soberania:mata", new Style(Blocks.JUNGLE_LOG, Blocks.JUNGLE_PLANKS, Blocks.JUNGLE_FENCE, Blocks.JUNGLE_FENCE_GATE, Blocks.JUNGLE_STAIRS, Blocks.PODZOL),
        "soberania:mar", new Style(Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_FENCE_GATE, Blocks.DARK_OAK_STAIRS, Blocks.GRAVEL),
        "soberania:vale", VALLEY);

    private Posts() {}

    static void keep(MinecraftServer server, NationData data) {
        ServerLevel level = server.overworld();
        for (Nation nation : data.world.nations.values()) {
            if (nation.isPlayer() || data.posts.containsKey(nation.id)) continue;
            for (ServerPlayer player : level.players()) {
                if (Math.abs(player.getX() - nation.x) > COMES_CLOSE || Math.abs(player.getZ() - nation.z) > COMES_CLOSE) continue;
                found(level, data, nation);
                return;
            }
        }
    }

    /** Where to find the post, even before it exists. */
    static BlockPos where(NationData data, Nation nation) {
        BlockPos post = data.posts.get(nation.id);
        return post != null ? post : new BlockPos(nation.x, 64, nation.z);
    }

    private static void found(ServerLevel level, NationData data, Nation nation) {
        BlockPos site = CapitalSite.near(level, nation.x, nation.z, RADIUS * 2 + 1);
        if (IMinecoloniesAPI.getInstance().getColonyManager().getColonyByPosFromWorld(level, site) != null) {
            // Somebody already lives here. The nation keeps its camp a little further from them.
            site = CapitalSite.near(level, nation.x + 400, nation.z, RADIUS * 2 + 1);
        }
        long start = System.nanoTime();
        build(level, nation, site);
        data.posts.put(nation.id, site);
        data.setDirty();
        SoberaniaBridge.LOG.info("Post of {} built at {} in {} ms", nation.name, site.toShortString(), (System.nanoTime() - start) / 1_000_000);
    }

    /** {@code site.y} is the ground: people stand one block above it. */
    private static void build(ServerLevel level, Nation nation, BlockPos site) {
        Style style = STYLES.getOrDefault(nation.culture, VALLEY);
        BlockState wool = wool(nation.color).defaultBlockState();
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                // Round corners look less like a box dropped from the sky.
                int distance = x * x + z * z;
                if (distance > RADIUS * RADIUS + 4) continue;
                ground(level, site.offset(x, 0, z), Math.abs(x) <= 1 || Math.abs(z) <= 1 && x > -4 && x < 4 ? style.ground : Blocks.GRASS_BLOCK);
                boolean edge = distance > (RADIUS - 1) * (RADIUS - 1) + 2;
                if (!edge) continue;
                BlockPos wall = site.offset(x, 1, z);
                if (Math.abs(x) <= 1 && Math.abs(z) > 5) {
                    if (x == 0) set(level, wall, style.gate.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.NORTH).setValue(FenceGateBlock.OPEN, true));
                    else for (int y = 0; y < 3; y++) set(level, wall.above(y), style.log.defaultBlockState());
                } else {
                    set(level, wall, style.log.defaultBlockState());
                    if ((x + z & 1) == 0) set(level, wall.above(), style.log.defaultBlockState());
                    else set(level, wall.above(), style.fence.defaultBlockState());
                }
            }
        }
        tent(level, site.offset(-5, 1, -3), style, wool);
        tent(level, site.offset(5, 1, -3), style, wool);
        counter(level, site.offset(0, 1, 4), style, wool);
        set(level, site.offset(3, 1, 3), Blocks.HAY_BLOCK.defaultBlockState());
        set(level, site.offset(-4, 1, 4), Blocks.BARREL.defaultBlockState());
        set(level, site.offset(-5, 1, 4), Blocks.BARREL.defaultBlockState());
        set(level, site.offset(0, 1, 0), Blocks.CAMPFIRE.defaultBlockState());
        for (int side : new int[]{-1, 1}) {
            BlockPos pole = site.offset(side * 3, 1, -6);
            for (int y = 0; y < 5; y++) set(level, pole.above(y), style.fence.defaultBlockState());
            set(level, pole.above(5), Blocks.LANTERN.defaultBlockState());
            for (int y = 2; y < 5; y++) set(level, pole.offset(side, y, 0), wool);
        }
        // Fences and gates were placed one by one: let each look at its neighbours now.
        for (BlockPos pos : BlockPos.betweenClosed(site.offset(-RADIUS, 1, -RADIUS), site.offset(RADIUS, 7, RADIUS))) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()) level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), FLAGS);
        }
        SoberaniaNpc keeper = SoberaniaContent.NPC.get().create(level);
        if (keeper == null) return;
        keeper.represent(KEEPER, nation.id, 0, "Posto de " + nation.name);
        keeper.moveTo(site.getX() + 0.5, site.getY() + 1, site.getZ() + 5.5, 180, 0);
        keeper.finalizeSpawn(level, level.getCurrentDifficultyAt(site), MobSpawnType.EVENT, null);
        level.addFreshEntity(keeper);
    }

    private static void tent(ServerLevel level, BlockPos middle, Style style, BlockState wool) {
        for (int z = -2; z <= 2; z++) {
            set(level, middle.offset(-2, 0, z), wool);
            set(level, middle.offset(2, 0, z), wool);
            set(level, middle.offset(-1, 1, z), wool);
            set(level, middle.offset(1, 1, z), wool);
            set(level, middle.offset(0, 2, z), wool);
        }
        for (int y = 0; y < 2; y++) set(level, middle.offset(0, y, -2), style.fence.defaultBlockState());
        set(level, middle.offset(0, 0, -1), Blocks.HAY_BLOCK.defaultBlockState());
    }

    private static void counter(ServerLevel level, BlockPos middle, Style style, BlockState wool) {
        for (int x = -2; x <= 2; x++) {
            set(level, middle.offset(x, 0, 0), style.stairs.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            for (int z = 0; z <= 2; z++) set(level, middle.offset(x, 3, z), (x & 1) == 0 ? wool : Blocks.WHITE_WOOL.defaultBlockState());
        }
        for (int x : new int[]{-2, 2}) {
            for (int z : new int[]{0, 2}) for (int y = z == 0 ? 1 : 0; y < 3; y++) set(level, middle.offset(x, y, z), style.fence.defaultBlockState());
        }
    }

    private static void ground(ServerLevel level, BlockPos pos, Block top) {
        int highest = Math.max(level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()), pos.getY() + CLEAR_ABOVE);
        for (int y = highest; y > pos.getY(); y--) set(level, pos.atY(y), Blocks.AIR.defaultBlockState());
        set(level, pos, top.defaultBlockState());
        for (int y = pos.getY() - 1; y > pos.getY() - DEEPEST; y--) {
            BlockPos below = pos.atY(y);
            if (level.getBlockState(below).isSolidRender(level, below)) return;
            set(level, below, Blocks.DIRT.defaultBlockState());
        }
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, FLAGS, 0);
    }

    /** The wool closest to the nation's color. */
    private static Block wool(int color) {
        DyeColor best = DyeColor.WHITE;
        double least = Double.MAX_VALUE;
        for (DyeColor dye : DyeColor.values()) {
            int other = dye.getTextureDiffuseColor();
            double red = (color >> 16 & 255) - (other >> 16 & 255), green = (color >> 8 & 255) - (other >> 8 & 255), blue = (color & 255) - (other & 255);
            double distance = red * red + green * green + blue * blue;
            if (distance >= least) continue;
            least = distance;
            best = dye;
        }
        return switch (best) {
            case ORANGE -> Blocks.ORANGE_WOOL;
            case MAGENTA -> Blocks.MAGENTA_WOOL;
            case LIGHT_BLUE -> Blocks.LIGHT_BLUE_WOOL;
            case YELLOW -> Blocks.YELLOW_WOOL;
            case LIME -> Blocks.LIME_WOOL;
            case PINK -> Blocks.PINK_WOOL;
            case GRAY -> Blocks.GRAY_WOOL;
            case LIGHT_GRAY -> Blocks.LIGHT_GRAY_WOOL;
            case CYAN -> Blocks.CYAN_WOOL;
            case PURPLE -> Blocks.PURPLE_WOOL;
            case BLUE -> Blocks.BLUE_WOOL;
            case BROWN -> Blocks.BROWN_WOOL;
            case GREEN -> Blocks.GREEN_WOOL;
            case RED -> Blocks.RED_WOOL;
            case BLACK -> Blocks.BLACK_WOOL;
            default -> Blocks.WHITE_WOOL;
        };
    }

    /** The keeper comes back if something took them away, as long as the post is loaded. */
    static void tend(ServerLevel level, NationData data) {
        data.posts.forEach((id, site) -> {
            Nation nation = data.world.nations.get(id);
            if (!level.isPositionEntityTicking(site)) return;
            var keepers = level.getEntitiesOfClass(SoberaniaNpc.class, new AABB(site).inflate(24), n -> n.npcId().equals(KEEPER) && n.nation() == id);
            // A fallen house leaves an empty camp behind.
            if (nation == null) keepers.forEach(SoberaniaNpc::discard);
        });
    }
}
