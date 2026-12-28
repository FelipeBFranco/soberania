package io.github.felipebfranco.soberania.bridge.capital;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.mission.Missions;
import io.github.manasmods.tensura.registry.effect.TensuraMobEffects;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/** Founds the capital when a world is created and looks after it from then on. */
public final class CapitalEvents {
    /** The palace stands north of the plaza: whoever arrives sees it first. */
    private static final float NORTH = 180;

    public static final ResourceLocation ARRIVED = ResourceLocation.fromNamespaceAndPath("soberania", "capital/chegada");

    private static boolean toBuild;
    private static boolean toSettle;
    /** Longest wait for the land before building anyway, in ticks. */
    private static final int PATIENCE = 20 * 180;
    private static @Nullable CapitalBuilder waiting;
    private static int waited;

    private CapitalEvents() {}

    /** A new world is choosing its spawn: choose the capital's lot and make its plaza the spawn. */
    @SubscribeEvent
    public static void onCreateSpawn(LevelEvent.CreateSpawnPosition event) {
        if (!BridgeConfig.CAPITAL.get() || !(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (level.getServer().getWorldData().isFlatWorld() || level.getServer().getWorldData().isDebugWorld()) return;
        try {
            CapitalPlan plan = CapitalPlan.load(level.registryAccess());
            long start = System.nanoTime();
            BlockPos site = CapitalSite.find(level, plan);
            plan(level.getServer(), plan, site);
            SoberaniaBridge.LOG.info("Capital lot at {} chosen in {} ms", site.toShortString(), (System.nanoTime() - start) / 1_000_000);
            event.getSettings().setSpawn(CapitalData.of(level.getServer()).center(), NORTH);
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
        CapitalRepair.stop();
        CapitalBelt.stop();
        builder(server).build();
        data.markBuilt();
        server.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, server);
        CapitalProtection.apply(server);
        CapitalSigns.showAll(server);
    }

    private static CapitalBuilder builder(MinecraftServer server) throws IOException {
        CapitalData data = CapitalData.of(server);
        return new CapitalBuilder(server.overworld(), CapitalPlan.load(server.registryAccess(), data.size()), data.origin());
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onServerStarted(ServerStartedEvent event) {
        toBuild = false;
        toSettle = false;
        waiting = null;
        waited = 0;
        CapitalRepair.stop();
        CapitalBelt.stop();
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
     * In single player the city goes up in the first tick, before the player can enter. A dedicated server first lets its land be
     * generated in the background, tick after tick, because its watchdog would take one very long tick for a frozen server.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFirstTick(ServerTickEvent.Pre event) {
        if (toSettle) update(event.getServer(), false);
        CapitalRepair.tick();
        CapitalBelt.tick();
        if (!toBuild) return;
        MinecraftServer server = event.getServer();
        if (server.isDedicatedServer()) {
            try {
                if (waiting == null) {
                    waiting = builder(server);
                    waiting.requestLand();
                    server.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, server);
                    SoberaniaBridge.LOG.info("Capital: generating the land");
                }
                if (++waited < PATIENCE && !waiting.landIsReady()) return;
            } catch (IOException | RuntimeException e) {
                SoberaniaBridge.LOG.error("The capital's land could not be prepared", e);
            }
        }
        finish(server);
    }

    private static void finish(MinecraftServer server) {
        toBuild = false;
        waiting = null;
        try {
            build(server);
        } catch (IOException | RuntimeException e) {
            SoberaniaBridge.LOG.error("The capital could not be built", e);
        }
    }

    /** Someone quicker than the land: the city goes up at once and they are put on the plaza. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // The game does not turn a newcomer to the spawn's angle, only who comes back from death.
        boolean newcomer = player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) == 0;
        if (toBuild) finish(player.server);
        else if (!newcomer) return;
        BlockPos center = CapitalData.of(player.server).center();
        if (center != null) player.teleportTo(player.server.overworld(), center.getX() + 0.5, center.getY(), center.getZ() + 0.5, NORTH, 0);
    }

    /** A city from an older version receives the people and the repairs it still lacks. Nothing else in it is touched. */
    static void update(MinecraftServer server, boolean again) {
        toSettle = false;
        try {
            CapitalRepair.start(server, builder(server), again);
        } catch (IOException | RuntimeException e) {
            SoberaniaBridge.LOG.error("The capital could not be brought up to date", e);
        }
    }

    /** After {@link #onLogin}, which may have just built the city. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onArrival(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) CapitalSigns.show(player);
    }

    /** No monsters appear on their own inside the walls, nor right outside them, even with the barrier down. */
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

    /**
     * The lot may lie on a land heavy with magicules, such as the ancient forest, whose air kills a newborn in seconds. Not in the city.
     * Who carries more magicules than their own body holds is still poisoned, here as anywhere.
     */
    @SubscribeEvent
    public static void onBadAir(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().dimension() != Level.OVERWORLD) return;
        MobEffectInstance effect = event.getEffectInstance();
        // The land's own poison comes as an ambient effect with no particles. That of a food, a spell or a blow does not, and stays.
        if (effect == null || !effect.isAmbient() || effect.isVisible() || !effect.is(TensuraMobEffects.getReference(TensuraMobEffects.MAGICULE_POISON))) return;
        BoundingBox area = CapitalData.of(player.server).area(CapitalBuilder.BELT);
        if (area == null || !area.isInside(player.blockPosition())) return;
        if (TensuraStorages.getExistenceFrom(player).getMagicule() <= EnergyHelper.getMaxMagicule(player)) event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 100 != 0 || player.level().dimension() != Level.OVERWORLD) return;
        BoundingBox area = CapitalData.of(player.server).area(0);
        if (area != null && area.isInside(player.blockPosition())) Missions.award(player, ARRIVED);
    }
}
