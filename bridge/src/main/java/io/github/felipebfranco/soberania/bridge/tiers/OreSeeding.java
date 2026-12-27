package io.github.felipebfranco.soberania.bridge.tiers;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.capital.CapitalData;
import com.minecolonies.api.IMinecoloniesAPI;
import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftblibrary.math.ChunkDimPos;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Puts the kingdom's ores in the world, ground generated before this mod included. Each chunk is looked at once: when it loads it waits in line,
 * a few leave the line per tick, and the chunk itself remembers it is done. Land that belongs to somebody is passed over, and asked again
 * the next time it loads.
 */
public final class OreSeeding {
    /** Raise it to give every chunk one more round of veins. */
    private static final int ROUND = 1;
    /** The islands around the dragon stay as they are. */
    private static final int OUTER_END = 64;

    private record Place(ResourceKey<Level> dimension, int low, int high, int largest, ModConfigSpec.IntValue rarity) {
        /** What counts as untouched rock there: the tag soberania:veio_de_(metal). */
        static TagKey<Block> rock(RoyalMetal metal) {
            return TagKey.create(Registries.BLOCK, TierContent.id("veio_de_" + metal.id));
        }
    }

    private static final Map<RoyalMetal, Place> PLACES = new EnumMap<>(Map.of(
        RoyalMetal.STIFLERITA, new Place(Level.OVERWORLD, -60, -12, 4, BridgeConfig.STIFLERITA_RARITY),
        RoyalMetal.VELARITA, new Place(Level.NETHER, 8, 118, 4, BridgeConfig.VELARITA_RARITY),
        RoyalMetal.SOBERANIO, new Place(Level.END, 8, 80, 3, BridgeConfig.SOBERANIO_RARITY)));

    private static final Map<ResourceKey<Level>, LongLinkedOpenHashSet> WAITING = new HashMap<>();
    private static long spent;
    private static long worst;
    private static int seen;
    private static int placed;

    private OreSeeding() {}

    private static RoyalMetal metalOf(ResourceKey<Level> dimension) {
        for (var place : PLACES.entrySet()) if (place.getValue().dimension == dimension) return place.getKey();
        return null;
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk) || metalOf(level.dimension()) == null) return;
        if (isDone(chunk)) return;
        WAITING.computeIfAbsent(level.dimension(), key -> new LongLinkedOpenHashSet()).add(chunk.getPos().toLong());
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (WAITING.isEmpty()) return;
        int left = BridgeConfig.VEINS_PER_TICK.get();
        long start = System.nanoTime();
        for (var lines = WAITING.entrySet().iterator(); lines.hasNext() && left > 0; ) {
            var line = lines.next();
            ServerLevel level = event.getServer().getLevel(line.getKey());
            LongLinkedOpenHashSet chunks = line.getValue();
            while (level != null && left > 0 && !chunks.isEmpty()) {
                long pos = chunks.removeFirstLong();
                LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(pos), ChunkPos.getZ(pos));
                // Gone before its turn: it comes back to the line when it loads again.
                if (chunk == null || isDone(chunk)) continue;
                seed(level, chunk);
                left--;
            }
            if (level == null || chunks.isEmpty()) lines.remove();
        }
        long took = System.nanoTime() - start;
        spent += took;
        worst = Math.max(worst, took);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WAITING.clear();
    }

    private static boolean isDone(LevelChunk chunk) {
        return chunk.hasData(TierContent.VEINS) && chunk.getData(TierContent.VEINS) >= ROUND;
    }

    private static void seed(ServerLevel level, LevelChunk chunk) {
        RoyalMetal metal = metalOf(level.dimension());
        ChunkPos pos = chunk.getPos();
        if (belongsToSomebody(level, pos)) return;
        seen++;
        Place place = PLACES.get(metal);
        Random random = new Random(Vein.seed(level.getSeed(), pos.x, pos.z, metal.ordinal() + 10 * ROUND));
        boolean here = metal != RoyalMetal.SOBERANIO || Math.max(Math.abs(pos.x), Math.abs(pos.z)) >= OUTER_END;
        if (here && place.rarity.get() > 0 && random.nextInt(place.rarity.get()) == 0) {
            TagKey<Block> rock = Place.rock(metal);
            BlockState ore = TierContent.ORES.get(metal).get().defaultBlockState();
            BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
            List<Vein.Spot> vein = Vein.find(random, place.low, place.high, place.largest, spot -> chunk.getBlockState(at(at, pos, spot)).is(rock));
            for (Vein.Spot spot : vein) level.setBlock(at(at, pos, spot).immutable(), ore, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            placed += vein.size();
        }
        chunk.setData(TierContent.VEINS, ROUND);
        chunk.setUnsaved(true);
    }

    private static BlockPos.MutableBlockPos at(BlockPos.MutableBlockPos at, ChunkPos chunk, Vein.Spot spot) {
        return at.set(chunk.getMinBlockX() + spot.x(), spot.y(), chunk.getMinBlockZ() + spot.z());
    }

    /** The capital, a colony, or ground claimed by a team. */
    private static boolean belongsToSomebody(ServerLevel level, ChunkPos pos) {
        if (level.dimension() == Level.OVERWORLD) {
            BoundingBox capital = CapitalData.of(level.getServer()).area(64);
            if (capital != null && capital.intersects(pos.getMinBlockX(), pos.getMinBlockZ(), pos.getMaxBlockX(), pos.getMaxBlockZ())) return true;
        }
        return Colony.owns(level, pos) || ModList.get().isLoaded("ftbchunks") && Claim.exists(level, pos);
    }

    private static final class Colony {
        static boolean owns(ServerLevel level, ChunkPos pos) {
            return IMinecoloniesAPI.getInstance().getColonyManager().getColonyByPosFromWorld(level, pos.getMiddleBlockPosition(64)) != null;
        }
    }

    private static final class Claim {
        static boolean exists(ServerLevel level, ChunkPos pos) {
            return FTBChunksAPI.api().isManagerLoaded() && FTBChunksAPI.api().getManager().getChunk(new ChunkDimPos(level.dimension(), pos.x, pos.z)) != null;
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("veios").requires(source -> source.hasPermission(2))
            .executes(context -> report(context, 8))
            .then(Commands.argument("chunks", IntegerArgumentType.integer(0, 16)).executes(context -> report(context, IntegerArgumentType.getInteger(context, "chunks")))));
    }

    /** Counts the ores in the loaded chunks around, and how much time the work has taken since the server started. */
    private static int report(CommandContext<CommandSourceStack> context, int reach) {
        ServerLevel level = context.getSource().getLevel();
        RoyalMetal metal = metalOf(level.dimension());
        ChunkPos middle = new ChunkPos(BlockPos.containing(context.getSource().getPosition()));
        int loaded = 0, done = 0, ores = 0;
        BlockPos first = null;
        for (int x = middle.x - reach; metal != null && x <= middle.x + reach; x++) {
            for (int z = middle.z - reach; z <= middle.z + reach; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                loaded++;
                if (isDone(chunk)) done++;
                Block ore = TierContent.ORES.get(metal).get();
                for (int i = 0; i < chunk.getSectionsCount(); i++) {
                    if (chunk.getSection(i).hasOnlyAir() || !chunk.getSection(i).maybeHas(state -> state.is(ore))) continue;
                    int bottom = level.getSectionYFromSectionIndex(i) << 4;
                    for (BlockPos pos : BlockPos.betweenClosed(chunk.getPos().getMinBlockX(), bottom, chunk.getPos().getMinBlockZ(), chunk.getPos().getMaxBlockX(), bottom + 15, chunk.getPos().getMaxBlockZ())) {
                        if (!chunk.getBlockState(pos).is(ore)) continue;
                        ores++;
                        if (first == null) first = pos.immutable();
                    }
                }
            }
        }
        int waiting = WAITING.values().stream().mapToInt(LongLinkedOpenHashSet::size).sum();
        String text = String.format("Veios: %d chunks carregados, %d prontos, %d minérios%s. Na fila: %d. Desde que o servidor subiu: %d chunks, %d minérios, %.2f ms no total, pior tique %.3f ms.",
            loaded, done, ores, first == null ? "" : " (um em " + first.toShortString() + ")", waiting, seen, placed, spent / 1e6, worst / 1e6);
        context.getSource().sendSuccess(() -> Component.literal(text), false);
        SoberaniaBridge.LOG.info(text);
        return ores;
    }
}
