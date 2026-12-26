package io.github.felipebfranco.soberania.bridge.nations;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.managers.interfaces.IRaiderManager;
import com.minecolonies.api.eventbus.events.colony.ColonyCreatedModEvent;
import com.minecolonies.api.eventbus.events.colony.ColonyDeletedModEvent;
import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.capital.CapitalData;
import io.github.felipebfranco.soberania.bridge.nations.core.ColonyDiplomacy;
import io.github.felipebfranco.soberania.bridge.nations.core.Culture;
import io.github.felipebfranco.soberania.bridge.nations.core.Nation;
import io.github.felipebfranco.soberania.bridge.nations.core.News;
import io.github.felipebfranco.soberania.bridge.nations.core.Raid;
import io.github.felipebfranco.soberania.bridge.nations.core.Relation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Moves the kingdoms along with the game's days and carries what they do into the world: news, envoys and raids. */
public final class Nations {
    private static final long DAY = 24_000;
    private static final int FEWEST = 5;
    private static final int MOST_LINES = 3;
    private static final int ENVOY_CHECK_TICKS = 100;

    private Nations() {}

    /** Once per game start: the colony mod's events live on its own bus. */
    public static void listenToColonies() {
        var bus = IMinecoloniesAPI.getInstance().getEventBus();
        bus.subscribe(ColonyCreatedModEvent.class, event -> onServer(server -> syncColonies(server, NationData.of(server))));
        bus.subscribe(ColonyDeletedModEvent.class, event -> onServer(server -> {
            NationData data = NationData.of(server);
            Nation nation = data.world.ofColony(event.getColony().getID());
            if (nation != null) forget(data, nation);
        }));
    }

    private static void onServer(Consumer<MinecraftServer> action) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && BridgeConfig.NATIONS.get()) server.execute(() -> action.accept(server));
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!BridgeConfig.NATIONS.get()) return;
        MinecraftServer server = event.getServer();
        NationData data = NationData.of(server);
        if (data.world.nations.values().stream().allMatch(Nation::isPlayer)) {
            long seed = server.overworld().getSeed();
            BlockPos center = CapitalData.of(server).center();
            if (center == null) center = server.overworld().getSharedSpawnPos();
            data.world.populate(seed, FEWEST + (int) Math.floorMod(seed, 3L), center.getX(), center.getZ());
            data.setDirty();
            SoberaniaBridge.LOG.info("{} nations founded", data.world.nations.size());
        }
        syncColonies(server, data);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (!BridgeConfig.NATIONS.get() || server.getTickCount() % 20 != 0) return;
        NationData data = NationData.of(server);
        if (data.world.nations.isEmpty()) return;
        long today = server.overworld().getDayTime() / DAY;
        // One step however many days were skipped, so that /time cannot set off ten wars at once.
        if (today > data.lastDay && data.lastDay >= 0) step(server, data);
        if (today != data.lastDay) {
            data.lastDay = today;
            data.setDirty();
        }
        if (server.getTickCount() % ENVOY_CHECK_TICKS == 0) Envoys.keep(server, data);
    }

    /** One day in the life of the world. */
    public static void step(MinecraftServer server, NationData data) {
        syncColonies(server, data);
        List<News> news = new ArrayList<>(data.world.step());
        ColonyDiplomacy.Day day = data.diplomacy.step(awakeColonies(data));
        news.addAll(day.news());
        for (Raid raid : day.raids()) {
            News announcement = march(data, raid);
            if (announcement != null) {
                news.add(announcement);
                data.world.chronicle.add(announcement);
            }
        }
        data.world.chronicle.addAll(day.news());
        data.setDirty();
        tell(server, news);
    }

    // Colonies.

    static @Nullable IColony colony(Nation nation) {
        return IMinecoloniesAPI.getInstance().getColonyManager().getAllColonies().stream().filter(c -> c.getID() == nation.colony).findFirst().orElse(null);
    }

    /** Every colony is a nation too. Its numbers are read from MineColonies, never invented. */
    private static void syncColonies(MinecraftServer server, NationData data) {
        Set<Integer> alive = new HashSet<>();
        for (IColony colony : IMinecoloniesAPI.getInstance().getColonyManager().getAllColonies()) {
            alive.add(colony.getID());
            Nation nation = data.world.ofColony(colony.getID());
            if (nation == null) {
                nation = data.world.addColony(colony.getID(), colony.getName(), colony.getCenter().getX(), colony.getCenter().getZ());
                data.diplomacy.founded(nation);
                News news = new News(data.world.day, 3, "Uma bandeira nova subiu no mapa: " + nation.name + ". As casas antigas já mandaram perguntar de quem é.");
                data.world.chronicle.add(news);
                tell(server, List.of(news));
            }
            nation.name = colony.getName();
            nation.population = colony.getCitizenManager().getCitizens().size();
        }
        for (Nation nation : List.copyOf(data.world.nations.values())) {
            if (nation.isPlayer() && !alive.contains(nation.colony)) forget(data, nation);
        }
        data.setDirty();
    }

    private static void forget(NationData data, Nation nation) {
        data.diplomacy.forget(nation);
        data.world.remove(nation);
        data.setDirty();
    }

    private static Set<Integer> awakeColonies(NationData data) {
        Set<Integer> awake = new HashSet<>();
        for (Nation nation : data.world.nations.values()) {
            if (!nation.isPlayer()) continue;
            IColony colony = colony(nation);
            if (colony != null && !colony.getImportantMessageEntityPlayers().isEmpty()) awake.add(nation.id);
        }
        return awake;
    }

    // Raids.

    /** Books tonight's raid with MineColonies, which still decides whether the colony is ready for one. */
    private static @Nullable News march(NationData data, Raid raid) {
        Nation attacker = data.world.nations.get(raid.nation());
        Nation target = data.world.nations.get(raid.colony());
        IColony colony = target == null ? null : colony(target);
        Culture culture = attacker == null ? null : NationRules.culture(attacker.culture);
        if (colony == null || culture == null) return null;
        IRaiderManager raiders = colony.getRaiderManager();
        int amount = (int) Math.round(raiders.calculateRaiderAmount(raiders.getColonyRaidLevel()) * raid.strength());
        if (!raiders.canRaid() || raiders.isRaided() || amount <= 0) return null;
        raiders.setRaidNextNight(new IRaiderManager.RaidSettings(false, culture.raiders(), false, amount, null));
        Relation relation = data.world.between(attacker, target);
        String reason = relation.memories.stream().min(Comparator.comparingInt(Relation.Memory::value)).map(Relation.Memory::reason).orElse("velhas contas");
        return new News(data.world.day, 3, attacker.name + " marcha contra " + target.name + ". Chegam ao cair da noite. Motivo: " + reason + ".");
    }

    // News.

    private static void tell(MinecraftServer server, List<News> news) {
        if (!BridgeConfig.NATION_NEWS.get() || news.isEmpty()) return;
        // The most important ones, told in the order they happened.
        long most = Math.max(MOST_LINES, news.stream().filter(n -> n.weight() >= 3).count());
        Set<News> chosen = new HashSet<>(news.stream().sorted(Comparator.comparingInt(News::weight).reversed()).limit(most).toList());
        for (News line : news) {
            if (!chosen.contains(line)) continue;
            server.getPlayerList().broadcastSystemMessage(prefix().append(Component.literal(line.text())
                .withStyle(line.weight() >= 3 ? ChatFormatting.YELLOW : ChatFormatting.GRAY)), false);
        }
    }

    static MutableComponent prefix() {
        return Component.literal("[Mundo] ").withStyle(style -> style.withColor(ChatFormatting.GOLD)
            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/soberania mundo"))
            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Ver os reinos e a crônica"))));
    }

    static void tellColony(IColony colony, String text) {
        for (Player player : colony.getImportantMessageEntityPlayers()) {
            if (player instanceof ServerPlayer) player.sendSystemMessage(prefix().append(Component.literal(text).withStyle(ChatFormatting.YELLOW)));
        }
    }

    /** Whether the player may speak for the colony. */
    static boolean governs(Player player, IColony colony) {
        return colony.getPermissions().getRank(player).isColonyManager();
    }
}
