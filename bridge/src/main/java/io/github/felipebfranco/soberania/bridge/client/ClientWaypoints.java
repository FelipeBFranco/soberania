package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.network.WaypointPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import xaero.common.minimap.waypoints.Waypoint;
import xaero.hud.minimap.BuiltInHudModules;
import xaero.hud.minimap.module.MinimapSession;
import xaero.hud.minimap.waypoint.WaypointColor;
import xaero.hud.minimap.waypoint.thirdparty.ThirdPartyWaypoints;
import xaero.hud.minimap.world.MinimapWorld;

import java.util.HashMap;
import java.util.Map;

/** Our waypoints on Xaero's minimap, kept apart from the ones the player makes. */
public final class ClientWaypoints {
    private static final boolean PRESENT = ModList.get().isLoaded("xaerominimap");
    private static final ResourceLocation ORIGIN = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "destinos");
    /** Waypoints that arrived before the minimap was ready. */
    private static final Map<String, WaypointPayload> WAITING = new HashMap<>();

    private ClientWaypoints() {}

    public static void receive(WaypointPayload payload) {
        if (!PRESENT) return;
        WAITING.put(payload.id(), payload);
        flush();
    }

    /** Called every client tick while something is waiting. */
    static void flush() {
        if (WAITING.isEmpty()) return;
        try {
            if (Xaero.apply(WAITING)) WAITING.clear();
        } catch (RuntimeException | LinkageError e) {
            // Xaero's classes are not a published API: a new version may move them.
            SoberaniaBridge.LOG.error("Could not talk to Xaero's Minimap; waypoints are off", e);
            WAITING.clear();
        }
    }

    static void clear() {
        WAITING.clear();
    }

    private static final class Xaero {
        static boolean apply(Map<String, WaypointPayload> payloads) {
            // Waypoints belong to a dimension, and every destination is in the overworld: wait until the player is there.
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null || level.dimension() != Level.OVERWORLD) return false;
            MinimapSession session = BuiltInHudModules.MINIMAP.getCurrentSession();
            MinimapWorld world = session == null ? null : session.getWorldManager().getAutoWorld();
            if (world == null) return false;
            ThirdPartyWaypoints waypoints = world.getContainer().getThirdPartyWaypointManager().get(ORIGIN);
            payloads.forEach((id, payload) -> {
                waypoints.remove(id);
                payload.pos().ifPresent(pos -> waypoints.add(id, waypoint(payload.name(), pos)));
            });
            return true;
        }

        private static Waypoint waypoint(String name, BlockPos pos) {
            return new Waypoint(pos.getX(), Math.max(pos.getY(), 64), pos.getZ(), name, name.substring(0, 1), WaypointColor.GOLD);
        }
    }
}
