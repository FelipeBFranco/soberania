package io.github.felipebfranco.soberania.bridge;

import com.mojang.logging.LogUtils;
import io.github.felipebfranco.soberania.bridge.adaptability.Absorption;
import io.github.felipebfranco.soberania.bridge.adaptability.AdaptabilityCommand;
import io.github.felipebfranco.soberania.bridge.adaptability.Surroundings;
import io.github.felipebfranco.soberania.bridge.capital.CapitalCommand;
import io.github.felipebfranco.soberania.bridge.capital.CapitalEvents;
import io.github.felipebfranco.soberania.bridge.capital.barrier.BarrierCommand;
import io.github.felipebfranco.soberania.bridge.capital.barrier.BarrierEvents;
import io.github.felipebfranco.soberania.bridge.colony.ColonyWatch;
import io.github.felipebfranco.soberania.bridge.compat.AdaptabilityWatch;
import io.github.felipebfranco.soberania.bridge.compat.Adaptation;
import io.github.felipebfranco.soberania.bridge.compat.ColonyLand;
import io.github.felipebfranco.soberania.bridge.compat.GroupPeace;
import io.github.felipebfranco.soberania.bridge.compat.GuildCompat;
import io.github.felipebfranco.soberania.bridge.compat.SophisticatedCompat;
import io.github.felipebfranco.soberania.bridge.destination.Destinations;
import io.github.felipebfranco.soberania.bridge.loot.ChestCleaner;
import io.github.felipebfranco.soberania.bridge.dungeon.DungeonStrength;
import io.github.felipebfranco.soberania.bridge.fate.FateCommand;
import io.github.felipebfranco.soberania.bridge.fate.FateTome;
import io.github.felipebfranco.soberania.bridge.mission.Mission;
import io.github.felipebfranco.soberania.bridge.mission.MissionBoard;
import io.github.felipebfranco.soberania.bridge.mission.Missions;
import io.github.felipebfranco.soberania.bridge.nations.Caravans;
import io.github.felipebfranco.soberania.bridge.nations.Contracts;
import io.github.felipebfranco.soberania.bridge.nations.KingdomWars;
import io.github.felipebfranco.soberania.bridge.nations.Governments;
import io.github.felipebfranco.soberania.bridge.nations.NationCommand;
import io.github.felipebfranco.soberania.bridge.nations.NationRules;
import io.github.felipebfranco.soberania.bridge.nations.Nations;
import io.github.felipebfranco.soberania.bridge.nations.WorldView;
import io.github.felipebfranco.soberania.bridge.network.AdaptationPayload;
import io.github.felipebfranco.soberania.bridge.network.BarrierAreaPayload;
import io.github.felipebfranco.soberania.bridge.network.BarrierTouchPayload;
import io.github.felipebfranco.soberania.bridge.network.CapitalSitePayload;
import io.github.felipebfranco.soberania.bridge.network.DialogueChoicePayload;
import io.github.felipebfranco.soberania.bridge.network.DialoguePayload;
import io.github.felipebfranco.soberania.bridge.network.GhostsPayload;
import io.github.felipebfranco.soberania.bridge.network.GuildTasksPayload;
import io.github.felipebfranco.soberania.bridge.network.LegionPayload;
import io.github.felipebfranco.soberania.bridge.network.LegionRefusalPayload;
import io.github.felipebfranco.soberania.bridge.network.LegionRequestPayload;
import io.github.felipebfranco.soberania.bridge.network.LegionStatePayload;
import io.github.felipebfranco.soberania.bridge.network.MissionBoardPayload;
import io.github.felipebfranco.soberania.bridge.network.CrystalStepPayload;
import io.github.felipebfranco.soberania.bridge.network.MetalEffectPayload;
import io.github.felipebfranco.soberania.bridge.network.MetalPowerPayload;
import io.github.felipebfranco.soberania.bridge.network.PassagePayload;
import io.github.felipebfranco.soberania.bridge.network.ShadowScenePayload;
import io.github.felipebfranco.soberania.bridge.network.ShopPayload;
import io.github.felipebfranco.soberania.bridge.network.ShopTradePayload;
import io.github.felipebfranco.soberania.bridge.network.SurroundingsPayload;
import io.github.felipebfranco.soberania.bridge.network.VassalAppearancePayload;
import io.github.felipebfranco.soberania.bridge.network.WaypointPayload;
import io.github.felipebfranco.soberania.bridge.npc.NpcDefinition;
import io.github.felipebfranco.soberania.bridge.npc.NpcDefinitions;
import io.github.felipebfranco.soberania.bridge.npc.NpcDialogue;
import io.github.felipebfranco.soberania.bridge.npc.Sayings;
import io.github.felipebfranco.soberania.bridge.npc.shop.Shop;
import io.github.felipebfranco.soberania.bridge.shadow.ShadowCommand;
import io.github.felipebfranco.soberania.bridge.shadow.ShadowEvents;
import io.github.felipebfranco.soberania.bridge.tiers.ArmorPowers;
import io.github.felipebfranco.soberania.bridge.tiers.MagicLink;
import io.github.felipebfranco.soberania.bridge.tiers.OreSeeding;
import io.github.felipebfranco.soberania.bridge.tiers.TierContent;
import io.github.felipebfranco.soberania.bridge.tiers.MiningPowers;
import io.github.felipebfranco.soberania.bridge.tiers.SwordPowers;
import io.github.felipebfranco.soberania.bridge.vassal.VassalEvents;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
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
 * The Soberania modpack's own mod: vassals (Tensura and MineColonies, ADR-007) the capital with its people and missions,
 * the nations that live beyond it, and the unique skill Shadow Tamer.
 */
@Mod(SoberaniaBridge.MOD_ID)
public final class SoberaniaBridge {
    public static final String MOD_ID = "soberania_bridge";
    public static final Logger LOG = LogUtils.getLogger();

    public SoberaniaBridge(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, BridgeConfig.SPEC);
        SoberaniaContent.register(modBus);
        TierContent.register(modBus);
        modBus.addListener(SoberaniaBridge::registerPayloads);
        ColonyLand.register();
        NeoForge.EVENT_BUS.register(VassalEvents.class);
        NeoForge.EVENT_BUS.register(Missions.class);
        NeoForge.EVENT_BUS.register(MissionBoard.class);
        NeoForge.EVENT_BUS.register(Destinations.class);
        NeoForge.EVENT_BUS.register(Sayings.class);
        NeoForge.EVENT_BUS.register(NpcDialogue.class);
        NeoForge.EVENT_BUS.register(CapitalEvents.class);
        NeoForge.EVENT_BUS.register(CapitalCommand.class);
        NeoForge.EVENT_BUS.register(BarrierEvents.class);
        NeoForge.EVENT_BUS.register(BarrierCommand.class);
        NeoForge.EVENT_BUS.register(Nations.class);
        NeoForge.EVENT_BUS.register(NationCommand.class);
        NeoForge.EVENT_BUS.register(Governments.class);
        NeoForge.EVENT_BUS.register(KingdomWars.class);
        NeoForge.EVENT_BUS.register(Caravans.class);
        NeoForge.EVENT_BUS.register(Contracts.class);
        NeoForge.EVENT_BUS.register(ColonyWatch.class);
        NeoForge.EVENT_BUS.register(DungeonStrength.class);
        NeoForge.EVENT_BUS.register(ShadowEvents.class);
        NeoForge.EVENT_BUS.register(GroupPeace.class);
        NeoForge.EVENT_BUS.register(ShadowCommand.class);
        NeoForge.EVENT_BUS.register(ChestCleaner.class);
        NeoForge.EVENT_BUS.register(FateCommand.class);
        NeoForge.EVENT_BUS.register(FateTome.class);
        NeoForge.EVENT_BUS.register(MiningPowers.class);
        NeoForge.EVENT_BUS.register(SwordPowers.class);
        NeoForge.EVENT_BUS.register(ArmorPowers.class);
        MagicLink.register();
        modBus.addListener(ArmorPowers::onConfig);
        NeoForge.EVENT_BUS.register(OreSeeding.class);
        if (ModList.get().isLoaded("sophisticatedcore")) SophisticatedCompat.register();
        if (ModList.get().isLoaded(AdaptabilityWatch.MOD_ID)) {
            AdaptabilityWatch.register();
            Adaptation.register();
            Surroundings.register();
            Absorption.register();
            AdaptabilityCommand.register();
        }
        NeoForge.EVENT_BUS.addListener(SoberaniaBridge::addReloadListeners);
        NeoForge.EVENT_BUS.addListener(SoberaniaBridge::onDatapackSync);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> NpcDialogue.forget(event.getEntity().getUUID()));
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("6");
        registrar.playToClient(ShopPayload.TYPE, ShopPayload.STREAM_CODEC, ShopPayload::handleOnClient);
        registrar.playToServer(ShopTradePayload.TYPE, ShopTradePayload.STREAM_CODEC, ShopTradePayload::handleOnServer);
        registrar.playToClient(VassalAppearancePayload.TYPE, VassalAppearancePayload.STREAM_CODEC, VassalAppearancePayload::handleOnClient);
        registrar.playToClient(DialoguePayload.TYPE, DialoguePayload.STREAM_CODEC, DialoguePayload::handleOnClient);
        registrar.playToClient(WaypointPayload.TYPE, WaypointPayload.STREAM_CODEC, WaypointPayload::handleOnClient);
        registrar.playToClient(GuildTasksPayload.TYPE, GuildTasksPayload.STREAM_CODEC, GuildTasksPayload::handleOnClient);
        registrar.playToClient(WorldView.TYPE, WorldView.STREAM_CODEC, WorldView::handleOnClient);
        registrar.playToClient(AdaptationPayload.TYPE, AdaptationPayload.STREAM_CODEC, AdaptationPayload::handleOnClient);
        registrar.playToClient(LegionPayload.TYPE, LegionPayload.STREAM_CODEC, LegionPayload::handleOnClient);
        registrar.playToClient(LegionStatePayload.TYPE, LegionStatePayload.STREAM_CODEC, LegionStatePayload::handleOnClient);
        registrar.playToClient(LegionRefusalPayload.TYPE, LegionRefusalPayload.STREAM_CODEC, LegionRefusalPayload::handleOnClient);
        registrar.playToClient(ShadowScenePayload.TYPE, ShadowScenePayload.STREAM_CODEC, ShadowScenePayload::handleOnClient);
        registrar.playToClient(BarrierAreaPayload.TYPE, BarrierAreaPayload.STREAM_CODEC, BarrierAreaPayload::handleOnClient);
        registrar.playToClient(BarrierTouchPayload.TYPE, BarrierTouchPayload.STREAM_CODEC, BarrierTouchPayload::handleOnClient);
        registrar.playToClient(PassagePayload.TYPE, PassagePayload.STREAM_CODEC, PassagePayload::handleOnClient);
        registrar.playToClient(CapitalSitePayload.TYPE, CapitalSitePayload.STREAM_CODEC, CapitalSitePayload::handleOnClient);
        registrar.playToClient(GhostsPayload.TYPE, GhostsPayload.STREAM_CODEC, GhostsPayload::handleOnClient);
        registrar.playToClient(MissionBoardPayload.TYPE, MissionBoardPayload.STREAM_CODEC, MissionBoardPayload::handleOnClient);
        registrar.playToClient(SurroundingsPayload.TYPE, SurroundingsPayload.STREAM_CODEC, SurroundingsPayload::handleOnClient);
        registrar.playToClient(MetalPowerPayload.TYPE, MetalPowerPayload.STREAM_CODEC, MetalPowerPayload::handleOnClient);
        registrar.playToClient(MetalEffectPayload.TYPE, MetalEffectPayload.STREAM_CODEC, MetalEffectPayload::handleOnClient);
        registrar.playToServer(CrystalStepPayload.TYPE, CrystalStepPayload.STREAM_CODEC, CrystalStepPayload::handleOnServer);
        registrar.playToServer(LegionRequestPayload.TYPE, LegionRequestPayload.STREAM_CODEC, LegionRequestPayload::handleOnServer);
        registrar.playToServer(DialogueChoicePayload.TYPE, DialogueChoicePayload.STREAM_CODEC, DialogueChoicePayload::handleOnServer);
    }

    private static void addReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new JsonDefinitions<>("npcs", NpcDefinition.CODEC, event.getRegistryAccess(), NpcDefinitions::replace));
        event.addListener(new JsonDefinitions<>("shops", Shop.CODEC, event.getRegistryAccess(), Shop::replace));
        event.addListener(new JsonDefinitions<>("missions", Mission.Chain.CODEC, event.getRegistryAccess(), Missions::replace));
        event.addListener(new JsonDefinitions<>("cultures", NationRules.cultureCodec(), event.getRegistryAccess(), NationRules::replaceCultures));
        event.addListener(new JsonDefinitions<>("world_events", NationRules.eventCodec(), event.getRegistryAccess(), NationRules::replaceEvents));
    }

    /** Runs when a player joins and after /reload. */
    private static void onDatapackSync(OnDatapackSyncEvent event) {
        event.getRelevantPlayers().forEach(GuildCompat::sendTasks);
        ServerPlayer joined = event.getPlayer();
        if (joined != null) Missions.restoreWaypoints(joined);
    }
}
