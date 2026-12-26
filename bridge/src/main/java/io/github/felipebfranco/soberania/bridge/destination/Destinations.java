package io.github.felipebfranco.soberania.bridge.destination;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.network.WaypointPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Finds the nearest structure in the overworld and points the player to it with a waypoint and a treasure map.
 * Searching is slow, so requests wait in line, a few milliseconds of work per tick, and answers are reused for players in the same area.
 */
public final class Destinations {
    private static final int CACHE_CELL = 256;
    private static final long WORK_PER_TICK = 12_000_000;

    private static final Queue<Request> QUEUE = new ArrayDeque<>();
    private static final Map<CacheKey, Optional<BlockPos>> CACHE = new HashMap<>();
    /** The search for the request at the head of the line, while it runs. */
    private static @Nullable StructureSearch running;
    private static @Nullable CacheKey runningKey;

    private record Request(UUID player, String structure, Consumer<Optional<BlockPos>> whenFound) {}

    private record CacheKey(String structure, int cellX, int cellZ) {}

    private Destinations() {}

    /** {@code structure} is an id or, with a leading #, a tag. The answer comes on a later tick, only if the player is still here. */
    public static void find(ServerPlayer player, String structure, Consumer<Optional<BlockPos>> whenFound) {
        QUEUE.add(new Request(player.getUUID(), structure, whenFound));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Request request = QUEUE.peek();
        if (request == null) return;
        ServerPlayer player = event.getServer().getPlayerList().getPlayer(request.player());
        if (player == null) {
            next();
            return;
        }
        if (running == null) {
            ServerLevel level = event.getServer().overworld();
            // Outside the overworld there is no "near": search from the spawn.
            BlockPos from = player.level() == level ? player.blockPosition() : level.getSharedSpawnPos();
            runningKey = new CacheKey(request.structure(), Math.floorDiv(from.getX(), CACHE_CELL), Math.floorDiv(from.getZ(), CACHE_CELL));
            Optional<HolderSet<Structure>> wanted = resolve(level.registryAccess().registryOrThrow(Registries.STRUCTURE), request.structure());
            if (wanted.isEmpty()) SoberaniaBridge.LOG.warn("Unknown structure {}", request.structure());
            if (wanted.isEmpty() || CACHE.containsKey(runningKey)) {
                Optional<BlockPos> known = CACHE.getOrDefault(runningKey, Optional.empty());
                next();
                request.whenFound().accept(known);
                return;
            }
            running = new StructureSearch(level, wanted.get(), from);
        }
        if (!running.step(WORK_PER_TICK)) return;
        Optional<BlockPos> found = running.result();
        SoberaniaBridge.LOG.info("Search for {}: {} after {} ms of work", request.structure(), found.map(BlockPos::toShortString).orElse("nothing"), running.workedMillis());
        CACHE.put(runningKey, found);
        next();
        request.whenFound().accept(found);
    }

    private static void next() {
        QUEUE.poll();
        running = null;
        runningKey = null;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        QUEUE.clear();
        CACHE.clear();
        next();
    }

    private static Optional<HolderSet<Structure>> resolve(Registry<Structure> registry, String structure) {
        if (structure.startsWith("#")) {
            return registry.getTag(TagKey.create(Registries.STRUCTURE, ResourceLocation.parse(structure.substring(1)))).map(tag -> tag);
        }
        return registry.getHolder(ResourceKey.create(Registries.STRUCTURE, ResourceLocation.parse(structure))).map(HolderSet::direct);
    }

    /** Shows a waypoint under {@code id} (a new one replaces the old) and, if asked, hands over a map with an X. */
    public static void guide(ServerPlayer player, String id, String name, BlockPos pos, boolean withMap) {
        PacketDistributor.sendToPlayer(player, new WaypointPayload(id, name, Optional.of(pos)));
        if (withMap) ItemHandlerHelper.giveItemToPlayer(player, map(player.server.overworld(), name, pos));
    }

    public static void clear(ServerPlayer player, String id) {
        PacketDistributor.sendToPlayer(player, new WaypointPayload(id, "", Optional.empty()));
    }

    public static int distance(ServerPlayer player, BlockPos pos) {
        return (int) Math.hypot(player.getX() - pos.getX(), player.getZ() - pos.getZ());
    }

    private static ItemStack map(ServerLevel level, String name, BlockPos pos) {
        ItemStack map = MapItem.create(level, pos.getX(), pos.getZ(), (byte) 2, true, true);
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, pos, "+", MapDecorationTypes.RED_X);
        map.set(DataComponents.CUSTOM_NAME, Component.literal("Mapa: " + name).withStyle(style -> style.withItalic(false)));
        return map;
    }
}
