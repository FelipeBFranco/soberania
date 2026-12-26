package io.github.felipebfranco.soberania.bridge.capital;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.mission.Missions;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.IOException;

/** Founds the capital when a world is created and looks after it from then on. */
public final class CapitalEvents {
    public static final ResourceLocation ARRIVED = ResourceLocation.fromNamespaceAndPath("soberania", "capital/chegada");

    private static boolean toBuild;
    private static boolean toSettle;

    private CapitalEvents() {}

    /** A new world is choosing its spawn: choose the capital's lot and make its plaza the spawn. */
    @SubscribeEvent
    public static void onCreateSpawn(LevelEvent.CreateSpawnPosition event) {
        if (!BridgeConfig.CAPITAL.get() || !(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (level.getServer().getWorldData().isFlatWorld() || level.getServer().getWorldData().isDebugWorld()) return;
        try {
            CapitalPlan plan = CapitalPlan.load(level.registryAccess());
            long start = System.nanoTime();
            BlockPos site = CapitalSite.find(level, Math.max(plan.width, plan.length));
            plan(level.getServer(), plan, site);
            SoberaniaBridge.LOG.info("Capital lot at {} chosen in {} ms", site.toShortString(), (System.nanoTime() - start) / 1_000_000);
            event.getSettings().setSpawn(CapitalData.of(level.getServer()).center(), 0);
            event.setCanceled(true);
        } catch (IOException | RuntimeException e) {
            SoberaniaBridge.LOG.error("This world will have no capital", e);
        }
    }

    /** {@code site.y} is the street height; the plan's plaza marker stands one block above the street. */
    static void plan(MinecraftServer server, CapitalPlan plan, BlockPos site) {
        BlockPos origin = new BlockPos(site.getX() - plan.center.getX(), site.getY() - plan.center.getY(), site.getZ() - plan.center.getZ());
        CapitalData.of(server).plan(origin, origin.offset(plan.center), new BlockPos(plan.width, plan.height, plan.length));
    }

    static void build(MinecraftServer server) throws IOException {
        CapitalData data = CapitalData.of(server);
        new CapitalBuilder(server.overworld(), CapitalPlan.load(server.registryAccess()), data.origin()).build();
        data.markBuilt();
        server.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, server);
        CapitalProtection.apply(server);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onServerStarted(ServerStartedEvent event) {
        toBuild = false;
        toSettle = false;
        CapitalData data = CapitalData.of(event.getServer());
        if (!data.isPlanned()) return;
        if (data.isBuilt()) {
            CapitalProtection.apply(event.getServer());
            toSettle = true;
            return;
        }
        toBuild = true;
    }

    /**
     * The city goes up in the server's first tick, before anyone can log in. Built while the server is still starting, its time
     * would add up with that of every other mod, and a slow machine would be taken for frozen by the watchdog.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFirstTick(ServerTickEvent.Pre event) {
        if (toSettle) settle(event.getServer());
        if (!toBuild) return;
        toBuild = false;
        try {
            build(event.getServer());
        } catch (IOException | RuntimeException e) {
            SoberaniaBridge.LOG.error("The capital could not be built", e);
        }
    }

    /** A city from an older version receives the people it still lacks. Nothing else in it is touched. */
    private static void settle(MinecraftServer server) {
        toSettle = false;
        try {
            int people = new CapitalBuilder(server.overworld(), CapitalPlan.load(server.registryAccess()), CapitalData.of(server).origin()).settle();
            if (people > 0) SoberaniaBridge.LOG.info("{} new people moved into the capital", people);
        } catch (IOException | RuntimeException e) {
            SoberaniaBridge.LOG.error("The capital's new people could not come", e);
        }
    }

    /** No monsters appear on their own inside the walls. Eggs, commands and spawners still work. */
    @SubscribeEvent
    public static void onSpawn(FinalizeSpawnEvent event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL && event.getSpawnType() != MobSpawnType.PATROL
            || event.getEntity().getType().getCategory() != MobCategory.MONSTER) return;
        ServerLevel level = event.getLevel().getLevel();
        if (level.dimension() != Level.OVERWORLD) return;
        BoundingBox area = CapitalData.of(level.getServer()).area(CapitalBuilder.BELT);
        if (area != null && event.getX() >= area.minX() && event.getX() <= area.maxX() && event.getZ() >= area.minZ() && event.getZ() <= area.maxZ()) {
            event.setSpawnCancelled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 100 != 0 || player.level().dimension() != Level.OVERWORLD) return;
        BoundingBox area = CapitalData.of(player.server).area(0);
        if (area != null && area.isInside(player.blockPosition())) Missions.award(player, ARRIVED);
    }
}
