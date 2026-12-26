package io.github.felipebfranco.soberania.bridge;

import com.mojang.logging.LogUtils;
import io.github.felipebfranco.soberania.bridge.capital.CapitalCommand;
import io.github.felipebfranco.soberania.bridge.capital.CapitalEvents;
import io.github.felipebfranco.soberania.bridge.compat.GuildCompat;
import io.github.felipebfranco.soberania.bridge.destination.Destinations;
import io.github.felipebfranco.soberania.bridge.mission.Mission;
import io.github.felipebfranco.soberania.bridge.mission.Missions;
import io.github.felipebfranco.soberania.bridge.network.DialogueChoicePayload;
import io.github.felipebfranco.soberania.bridge.network.DialoguePayload;
import io.github.felipebfranco.soberania.bridge.network.GuildTasksPayload;
import io.github.felipebfranco.soberania.bridge.network.VassalAppearancePayload;
import io.github.felipebfranco.soberania.bridge.network.WaypointPayload;
import io.github.felipebfranco.soberania.bridge.npc.NpcDefinition;
import io.github.felipebfranco.soberania.bridge.npc.NpcDefinitions;
import io.github.felipebfranco.soberania.bridge.npc.NpcDialogue;
import io.github.felipebfranco.soberania.bridge.vassal.VassalEvents;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;

/**
 * The Soberania modpack's own mod: vassals (Tensura and MineColonies, ADR-007) and the capital with its people and missions.
 */
@Mod(SoberaniaBridge.MOD_ID)
public final class SoberaniaBridge {
    public static final String MOD_ID = "soberania_bridge";
    public static final Logger LOG = LogUtils.getLogger();

    public SoberaniaBridge(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, BridgeConfig.SPEC);
        SoberaniaContent.register(modBus);
        modBus.addListener(SoberaniaBridge::registerPayloads);
        NeoForge.EVENT_BUS.register(VassalEvents.class);
        NeoForge.EVENT_BUS.register(Missions.class);
        NeoForge.EVENT_BUS.register(Destinations.class);
        NeoForge.EVENT_BUS.register(CapitalEvents.class);
        NeoForge.EVENT_BUS.register(CapitalCommand.class);
        NeoForge.EVENT_BUS.addListener(SoberaniaBridge::addReloadListeners);
        NeoForge.EVENT_BUS.addListener(SoberaniaBridge::onDatapackSync);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> NpcDialogue.forget(event.getEntity().getUUID()));
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("2");
        registrar.playToClient(VassalAppearancePayload.TYPE, VassalAppearancePayload.STREAM_CODEC, VassalAppearancePayload::handleOnClient);
        registrar.playToClient(DialoguePayload.TYPE, DialoguePayload.STREAM_CODEC, DialoguePayload::handleOnClient);
        registrar.playToClient(WaypointPayload.TYPE, WaypointPayload.STREAM_CODEC, WaypointPayload::handleOnClient);
        registrar.playToClient(GuildTasksPayload.TYPE, GuildTasksPayload.STREAM_CODEC, GuildTasksPayload::handleOnClient);
        registrar.playToServer(DialogueChoicePayload.TYPE, DialogueChoicePayload.STREAM_CODEC, DialogueChoicePayload::handleOnServer);
    }

    private static void addReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new JsonDefinitions<>("npcs", NpcDefinition.CODEC, event.getRegistryAccess(), NpcDefinitions::replace));
        event.addListener(new JsonDefinitions<>("missions", Mission.Chain.CODEC, event.getRegistryAccess(), Missions::replace));
    }

    /** Runs when a player joins and after /reload. */
    private static void onDatapackSync(OnDatapackSyncEvent event) {
        event.getRelevantPlayers().forEach(GuildCompat::sendTasks);
        ServerPlayer joined = event.getPlayer();
        if (joined != null) Missions.restoreWaypoints(joined);
    }
}
