package io.github.felipebfranco.soberania.bridge.colony;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.permissions.Action;
import com.minecolonies.api.colony.requestsystem.manager.IRequestManager;
import com.minecolonies.api.colony.requestsystem.request.IRequest;
import com.minecolonies.api.colony.requestsystem.requestable.deliveryman.IDeliverymanRequestable;
import com.minecolonies.api.colony.requestsystem.token.IToken;
import com.minecolonies.api.entity.citizen.VisibleCitizenStatus;
import com.minecolonies.api.entity.pathfinding.IMinecoloniesNavigator;
import com.minecolonies.core.entity.pathfinding.navigation.PathingStuckHandler;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Says in plain words why the people of a colony are not working: what they wait for from the player, who stopped on purpose,
 * and the places where they keep getting stuck. Reads only; nothing here changes what citizens do.
 */
public final class ColonyWatch {
    private static final int LOOK_EVERY = 20;
    private static final int DAY = 24_000;
    /** Early morning, when the working day starts. */
    private static final int MORNING = 1_000;
    /** The first levels are the navigator hesitating; from here on it skips parts of the path or teleports the citizen. */
    private static final int REALLY_STUCK = 3;
    private static final int SAME_PLACE = 6;
    private static final int KEPT_DAYS = 3;
    private static final int KEPT_PLACES = 40;
    private static final int SHOWN = 6;

    /** Colony numbers start over in each dimension. */
    private record ColonyKey(ResourceKey<Level> dimension, int id) {
        static ColonyKey of(IColony colony) {
            return new ColonyKey(colony.getDimension(), colony.getID());
        }
    }

    private record CitizenKey(ColonyKey colony, int citizen) {}

    private static final class Trouble {
        final BlockPos pos;
        int times;
        long last;

        Trouble(BlockPos pos) {
            this.pos = pos;
        }
    }

    private static final Map<CitizenKey, Integer> LEVELS = new HashMap<>();
    private static final Map<ColonyKey, List<Trouble>> TROUBLES = new HashMap<>();

    private ColonyWatch() {}

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("soberania").then(Commands.literal("colonos").executes(ColonyWatch::report)));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LEVELS.clear();
        TROUBLES.clear();
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % LOOK_EVERY != 0) return;
        boolean morning = server.overworld().getDayTime() % DAY / LOOK_EVERY == MORNING / LOOK_EVERY;
        for (IColony colony : IMinecoloniesAPI.getInstance().getColonyManager().getAllColonies()) {
            if (colony.getWorld() == null || !colony.isActive()) continue;
            watchPaths(colony);
            if (morning) greet(server, colony);
        }
    }

    private static void watchPaths(IColony colony) {
        long now = colony.getWorld().getGameTime();
        ColonyKey colonyKey = ColonyKey.of(colony);
        for (ICitizenData citizen : colony.getCitizenManager().getCitizens()) {
            citizen.getEntity().ifPresent(entity -> {
                if (!(entity.getNavigation() instanceof IMinecoloniesNavigator navigator)
                    || !(navigator.getStuckHandler() instanceof PathingStuckHandler<?> handler)) return;
                CitizenKey key = new CitizenKey(colonyKey, citizen.getId());
                int level = handler.getStuckLevel();
                Integer before = LEVELS.put(key, level);
                if (level >= REALLY_STUCK && (before == null || before < REALLY_STUCK)) remember(colonyKey, entity.blockPosition(), now);
            });
        }
    }

    private static void remember(ColonyKey colony, BlockPos pos, long now) {
        List<Trouble> places = TROUBLES.computeIfAbsent(colony, id -> new ArrayList<>());
        places.removeIf(place -> now - place.last > (long) KEPT_DAYS * DAY);
        Trouble place = places.stream().filter(p -> p.pos.closerThan(pos, SAME_PLACE)).findFirst().orElse(null);
        if (place == null) {
            if (places.size() >= KEPT_PLACES) places.remove(places.stream().min(Comparator.comparingLong(p -> p.last)).orElseThrow());
            places.add(place = new Trouble(pos.immutable()));
        }
        place.times++;
        place.last = now;
    }

    /** One line a day, and only when somebody waits for the player. */
    private static void greet(MinecraftServer server, IColony colony) {
        int waiting = waiting(colony).size();
        if (waiting == 0) return;
        Component line = Component.literal("[" + colony.getName() + "] ").withStyle(ChatFormatting.GOLD)
            .append(Component.literal((waiting == 1 ? "1 pedido espera" : waiting + " pedidos esperam") + " por você. ").withStyle(ChatFormatting.YELLOW))
            .append(link("[Ver]", "/soberania colonos", "O que falta e quem está parado"));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (governs(player, colony)) player.sendSystemMessage(line);
        }
    }

    private static int report(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        IColony colony = colonyOf(player);
        if (colony == null) {
            context.getSource().sendFailure(Component.literal("Você ainda não faz parte de nenhuma colônia deste mundo."));
            return 0;
        }
        List<MutableComponent> lines = new ArrayList<>();
        lines.add(Component.literal("Colonos de " + colony.getName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        addRequests(lines, colony);
        addStops(lines, colony);
        addTroubles(lines, colony);
        if (lines.size() == 1) lines.add(Component.literal("Ninguém está esperando nada e ninguém travou no caminho.").withStyle(ChatFormatting.GREEN));
        for (Component line : lines) player.sendSystemMessage(line);
        return lines.size() - 1;
    }

    private static void addRequests(List<MutableComponent> lines, IColony colony) {
        List<IRequest<?>> waiting = waiting(colony);
        if (waiting.isEmpty()) return;
        lines.add(heading("Esperam por você: ninguém na colônia tem ou sabe fazer"));
        // The same thing asked by the same worker is one line, however many requests it took.
        Map<String, MutableComponent> shown = new LinkedHashMap<>();
        for (IRequest<?> request : waiting) {
            MutableComponent line = Component.literal("• ").append(request.getRequester().getRequesterDisplayName(colony.getRequestManager(), request))
                .append(": ").append(request.getShortDisplayString().copy().withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY);
            shown.putIfAbsent(line.getString(), line);
        }
        shown.values().stream().limit(SHOWN).forEach(lines::add);
        if (shown.size() > SHOWN) lines.add(Component.literal("e mais " + (shown.size() - SHOWN) + ". A prancheta da colônia mostra todos.").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static void addStops(List<MutableComponent> lines, IColony colony) {
        Map<String, Integer> reasons = new LinkedHashMap<>();
        for (ICitizenData citizen : colony.getCitizenManager().getCitizens()) {
            String reason = reason(citizen);
            if (reason != null) reasons.merge(reason, 1, Integer::sum);
        }
        if (reasons.isEmpty()) return;
        lines.add(heading("Parados por outro motivo"));
        reasons.forEach((reason, count) -> lines.add(Component.literal("• " + count + " " + reason).withStyle(ChatFormatting.GRAY)));
    }

    /** Why this citizen is not working, or null when there is nothing the player should know. */
    private static String reason(ICitizenData citizen) {
        if (citizen.isChild()) return null;
        VisibleCitizenStatus status = citizen.getStatus();
        if (status == VisibleCitizenStatus.SICK) return "doente: precisa de hospital";
        if (status == VisibleCitizenStatus.RAIDED) return "se escondendo do ataque";
        if (status == VisibleCitizenStatus.MOURNING) return "de luto: volta amanhã";
        if (status == VisibleCitizenStatus.BAD_WEATHER) return "esperando a chuva passar";
        if (citizen.getSaturation() <= 0) return "com fome: falta comida no restaurante ou em casa";
        if (citizen.getHomeBuilding() == null) return "sem casa";
        if (citizen.getJob() == null) return "sem trabalho: falta cabana ou vaga";
        return null;
    }

    private static void addTroubles(List<MutableComponent> lines, IColony colony) {
        List<Trouble> places = TROUBLES.getOrDefault(ColonyKey.of(colony), List.of()).stream().filter(place -> place.times > 1)
            .sorted(Comparator.comparingInt((Trouble place) -> place.times).reversed()).limit(3).toList();
        if (places.isEmpty()) return;
        lines.add(heading("Onde eles travam no caminho"));
        for (Trouble place : places) {
            lines.add(Component.literal("• x " + place.pos.getX() + ", y " + place.pos.getY() + ", z " + place.pos.getZ() + " (" + place.times + " vezes). "
                + "Veja se há porta estreita, corrimão ou degrau alto.").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Requests that fell to the player because nobody in the colony has the item or can make it. */
    private static List<IRequest<?>> waiting(IColony colony) {
        IRequestManager manager = colony.getRequestManager();
        List<IRequest<?>> found = new ArrayList<>();
        // A new request spends its first minutes being retried before MineColonies hands it to the player. Nobody has the item by then either.
        for (Collection<IToken<?>> tokens : List.of(manager.getPlayerResolver().getAllAssignedRequests(), manager.getRetryingRequestResolver().getAllAssignedRequests())) {
            for (IToken<?> token : tokens) {
                IRequest<?> request = manager.getRequestForToken(token);
                if (request != null && !(request.getRequest() instanceof IDeliverymanRequestable)) found.add(request);
            }
        }
        return found;
    }

    /** The colony the player stands in, if they belong to it, or else the one they own. */
    private static IColony colonyOf(ServerPlayer player) {
        IColony here = IMinecoloniesAPI.getInstance().getColonyManager().getColonyByPosFromWorld(player.level(), player.blockPosition());
        if (here != null && governs(player, here)) return here;
        return IMinecoloniesAPI.getInstance().getColonyManager().getAllColonies().stream()
            .filter(colony -> colony.getPermissions().getOwner().equals(player.getUUID())).findFirst().orElse(null);
    }

    private static boolean governs(ServerPlayer player, IColony colony) {
        return colony.getPermissions().hasPermission(player, Action.MANAGE_HUTS);
    }

    private static MutableComponent heading(String text) {
        return Component.literal(text).withStyle(ChatFormatting.YELLOW);
    }

    private static Component link(String text, String command, String hint) {
        return Component.literal(text).withStyle(style -> style.withColor(ChatFormatting.AQUA)
            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(hint))));
    }
}
