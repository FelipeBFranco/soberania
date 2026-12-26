package io.github.felipebfranco.soberania.bridge.nations;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.permissions.Action;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.felipebfranco.soberania.bridge.nations.core.Nation;
import io.github.felipebfranco.soberania.bridge.nations.core.News;
import io.github.felipebfranco.soberania.bridge.shadow.Legions;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Peace and war between the kingdoms of different players. */
public final class KingdomWars {
    private static final int SECOND = 20;
    private static final int MINUTE = 60 * SECOND;
    private static final int TIME_TO_ANSWER = 5 * MINUTE;
    private static final int TIME_TO_PREPARE = MINUTE;
    private static final int LENGTH = 15 * MINUTE;
    /** A side with nobody online for this long ends the war at the current score. */
    private static final int ABANDONED = 3 * MINUTE;
    private static final int POINTS_TO_WIN = 7;
    private static final int MOST_STAKE = 500;
    private static final int GRUDGE = -20;
    private static final int GRUDGE_DAYS = 30;

    private static final Map<KingdomWar, ServerBossEvent> BARS = new HashMap<>();

    private KingdomWars() {}

    // Commands.

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("soberania").then(Commands.literal("guerra").executes(KingdomWars::explain)
            .then(Commands.literal("desafiar").then(Commands.argument("pratas", IntegerArgumentType.integer(0, MOST_STAKE))
                .then(Commands.argument("reino", StringArgumentType.greedyString())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(NationData.of(context.getSource().getServer()).world.nations.values()
                        .stream().filter(Nation::isPlayer).map(n -> n.name), builder))
                    .executes(KingdomWars::challenge))))
            .then(Commands.literal("aceitar").executes(KingdomWars::accept))
            .then(Commands.literal("recusar").executes(KingdomWars::refuse))));
    }

    private static int explain(CommandContext<CommandSourceStack> context) {
        context.getSource().sendSuccess(() -> Component.literal("""
            Guerra entre reinos de jogadores, só com o aceite dos dois lados.
            Cada lado aposta a mesma prata. Um ponto por adversário derrotado, em qualquer lugar fora da Capital.
            Vence quem fizer 7 pontos ou estiver na frente em 15 minutos, e leva as duas apostas.
            Nada quebra e ninguém perde item: quem cai acorda na própria Prefeitura.
            /soberania guerra desafiar <pratas> <reino>"""), false);
        return 1;
    }

    private static int challenge(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        NationData data = NationData.of(player.server);
        int stake = IntegerArgumentType.getInteger(context, "pratas");
        String name = StringArgumentType.getString(context, "reino").trim();
        Nation mine = governedBy(player, data);
        if (mine == null) return fail(context, "Só quem governa uma colônia declara guerra.");
        Nation other = data.world.nations.values().stream().filter(n -> n.isPlayer() && n != mine && n.name.equalsIgnoreCase(name)).findFirst().orElse(null);
        if (other == null) return fail(context, "Não há reino de jogador com esse nome.");
        if (data.wars.stream().anyMatch(w -> w.involves(mine.id) || w.involves(other.id))) return fail(context, "Um dos dois reinos já tem guerra ou desafio em aberto.");
        IColony theirs = Nations.colony(other);
        if (theirs == null || governors(player.server, theirs).isEmpty()) return fail(context, "Ninguém que governa " + other.name + " está no jogo agora.");
        if (!EnvoyTalk.payBronze(player, stake * EnvoyTalk.BRONZE_PER_SILVER)) return fail(context, "Você não tem " + stake + " pratas para apostar.");
        data.wars.add(new KingdomWar(mine.id, other.id, player.getUUID(), Util.NIL_UUID, stake, now(player.server) + TIME_TO_ANSWER));
        data.setDirty();
        Component call = Nations.prefix().append(Component.literal(mine.name + " desafia " + other.name + " para a guerra, valendo " + stake + " pratas de cada lado. ").withStyle(ChatFormatting.YELLOW))
            .append(button("[Aceitar]", "/soberania guerra aceitar", ChatFormatting.GREEN)).append(" ").append(button("[Recusar]", "/soberania guerra recusar", ChatFormatting.RED));
        governors(player.server, theirs).forEach(p -> p.sendSystemMessage(call));
        context.getSource().sendSuccess(() -> Component.literal("Desafio enviado. " + other.name + " tem 5 minutos para responder."), false);
        return 1;
    }

    private static int accept(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        NationData data = NationData.of(player.server);
        KingdomWar war = challengeTo(player, data);
        if (war == null) return fail(context, "Não há desafio esperando a sua resposta.");
        if (!EnvoyTalk.payBronze(player, war.stake * EnvoyTalk.BRONZE_PER_SILVER)) return fail(context, "Para aceitar, você precisa apostar " + war.stake + " pratas também.");
        long now = now(player.server);
        war.payers[1] = player.getUUID();
        war.state = KingdomWar.FOUGHT;
        war.starts = now + TIME_TO_PREPARE;
        war.ends = war.starts + LENGTH;
        war.seen[0] = war.seen[1] = now;
        data.setDirty();
        announce(player.server, data, name(data, war, 0) + " e " + name(data, war, 1) + " estão em guerra. A luta começa em um minuto.");
        return 1;
    }

    private static int refuse(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        NationData data = NationData.of(player.server);
        KingdomWar war = challengeTo(player, data);
        if (war == null) return fail(context, "Não há desafio esperando a sua resposta.");
        drop(player.server, data, war, name(data, war, 1) + " recusou a guerra.");
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> context, String text) {
        context.getSource().sendFailure(Component.literal(text));
        return 0;
    }

    private static Component button(String text, String command, ChatFormatting color) {
        return Component.literal(text).withStyle(style -> style.withColor(color).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)));
    }

    // The war itself.

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % SECOND != 0) return;
        NationData data = NationData.of(server);
        for (KingdomWar war : List.copyOf(data.wars)) tick(server, data, war);
    }

    private static void tick(MinecraftServer server, NationData data, KingdomWar war) {
        long now = now(server);
        if (colonyOf(data, war, 0) == null || colonyOf(data, war, 1) == null) {
            drop(server, data, war, "Um dos reinos deixou de existir. A guerra acabou sem vencedor.");
            return;
        }
        if (war.state == KingdomWar.CHALLENGED) {
            if (now >= war.ends) drop(server, data, war, name(data, war, 1) + " não respondeu ao desafio.");
            return;
        }
        for (int side = 0; side < 2; side++) {
            if (war.seen[side] == KingdomWar.NOT_YET) war.seen[side] = now;
        }
        ServerBossEvent bar = BARS.computeIfAbsent(war, w -> new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            int side = side(player, data, war);
            if (side >= 0) {
                war.seen[side] = now;
                bar.addPlayer(player);
            } else bar.removePlayer(player);
        }
        long left = Math.max(0, (now < war.starts ? war.starts : war.ends) - now) / SECOND;
        bar.setName(Component.literal(name(data, war, 0) + " " + war.points[0] + " × " + war.points[1] + " " + name(data, war, 1)
            + (now < war.starts ? " · começa em " : " · ") + left / 60 + ":" + (left % 60 < 10 ? "0" : "") + left % 60));
        bar.setProgress(now < war.starts ? 1 : Math.clamp((war.ends - now) / (float) LENGTH, 0, 1));
        if (now >= war.ends || now - war.seen[0] > ABANDONED || now - war.seen[1] > ABANDONED) finish(server, data, war);
    }

    /** Falling in a war is a defeat, not a death: the player wakes up at home with everything in the pockets. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer fallen) || !(attacker(event.getSource()) instanceof ServerPlayer winner) || winner == fallen) return;
        NationData data = NationData.of(fallen.server);
        KingdomWar war = between(winner, fallen, data);
        if (war == null) return;
        event.setCanceled(true);
        int side = side(winner, data, war);
        war.points[side]++;
        data.setDirty();
        fallen.setHealth(fallen.getMaxHealth());
        fallen.clearFire();
        fallen.stopRiding();
        fallen.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 10 * SECOND, 4));
        IColony home = colonyOf(data, war, 1 - side);
        if (home != null) sendHome(fallen, home);
        fallen.server.getPlayerList().broadcastSystemMessage(Nations.prefix().append(Component.literal(winner.getGameProfile().getName() + " derrotou "
            + fallen.getGameProfile().getName() + ". " + name(data, war, 0) + " " + war.points[0] + " × " + war.points[1] + " " + name(data, war, 1) + ".").withStyle(ChatFormatting.GRAY)), false);
        if (war.points[side] >= POINTS_TO_WIN) finish(fallen.server, data, war);
    }

    /** At home nobody hits you, unless your kingdoms are at war. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer victim) || !(attacker(event.getSource()) instanceof ServerPlayer attacker) || attacker == victim) return;
        IColony here = IMinecoloniesAPI.getInstance().getColonyManager().getColonyByPosFromWorld(victim.level(), victim.blockPosition());
        if (here == null || !belongs(victim, here) || belongs(attacker, here)) return;
        if (between(attacker, victim, NationData.of(victim.server)) == null) event.setCanceled(true);
    }

    private static @Nullable Object attacker(DamageSource source) {
        Entity shadowOwner = Legions.ownerOrSelf(source.getEntity());
        return shadowOwner instanceof OwnableEntity pet ? pet.getOwner() : shadowOwner;
    }

    private static void sendHome(ServerPlayer player, IColony colony) {
        ServerLevel level = player.server.getLevel(colony.getDimension());
        if (level == null) return;
        BlockPos center = colony.getCenter();
        level.getChunk(center);
        for (BlockPos pos : BlockPos.withinManhattan(center, 6, 2, 6)) {
            Vec3 spot = DismountHelper.findSafeDismountLocation(EntityType.PLAYER, level, pos, true);
            if (spot != null) {
                player.teleportTo(level, spot.x, spot.y, spot.z, player.getYRot(), player.getXRot());
                return;
            }
        }
        BlockPos roof = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, center);
        player.teleportTo(level, roof.getX() + 0.5, roof.getY(), roof.getZ() + 0.5, player.getYRot(), player.getXRot());
    }

    // Endings.

    private static void finish(MinecraftServer server, NationData data, KingdomWar war) {
        int winner = Integer.compare(war.points[0], war.points[1]);
        String score = " por " + Math.max(war.points[0], war.points[1]) + " a " + Math.min(war.points[0], war.points[1]);
        if (winner == 0) {
            drop(server, data, war, "A guerra entre " + name(data, war, 0) + " e " + name(data, war, 1) + " acabou empatada.");
        } else {
            int side = winner > 0 ? 0 : 1;
            String text = name(data, war, side) + " venceu " + name(data, war, 1 - side) + score + (war.stake > 0 ? " e levou " + war.stake * 2 + " pratas." : ".");
            close(data, war);
            pay(server, data, war.payers[side], war.stake * 2);
            announce(server, data, text);
        }
        Nation a = data.world.nations.get(war.sides[0]);
        Nation b = data.world.nations.get(war.sides[1]);
        if (a != null && b != null) data.world.between(a, b).remember("guerra entre os dois", GRUDGE, data.world.day + GRUDGE_DAYS);
    }

    /** Ends without a winner: everyone gets their own stake back. */
    private static void drop(MinecraftServer server, NationData data, KingdomWar war, String text) {
        close(data, war);
        pay(server, data, war.payers[0], war.stake);
        if (war.state == KingdomWar.FOUGHT) pay(server, data, war.payers[1], war.stake);
        announce(server, data, text);
    }

    private static void close(NationData data, KingdomWar war) {
        data.wars.remove(war);
        data.setDirty();
        ServerBossEvent bar = BARS.remove(war);
        if (bar != null) bar.removeAllPlayers();
    }

    /** Money for someone who is away waits until they come back. */
    private static void pay(MinecraftServer server, NationData data, UUID who, int silver) {
        if (silver <= 0) return;
        ServerPlayer player = server.getPlayerList().getPlayer(who);
        if (player != null) EnvoyTalk.giveBronze(player, silver * EnvoyTalk.BRONZE_PER_SILVER);
        else data.owed.merge(who, silver, Integer::sum);
        data.setDirty();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        NationData data = NationData.of(player.server);
        Integer silver = data.owed.remove(player.getUUID());
        if (silver == null) return;
        pay(player.server, data, player.getUUID(), silver);
        player.sendSystemMessage(Nations.prefix().append("A guerra acabou enquanto você estava fora. " + silver + " pratas são suas."));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        BARS.clear();
    }

    private static void announce(MinecraftServer server, NationData data, String text) {
        News news = new News(data.world.day, 3, text);
        data.world.chronicle.add(news);
        data.setDirty();
        Nations.tell(server, List.of(news));
    }

    // Who is who.

    private static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    private static @Nullable Nation governedBy(ServerPlayer player, NationData data) {
        Nation found = null;
        for (Nation nation : data.world.nations.values()) {
            IColony colony = nation.isPlayer() ? Nations.colony(nation) : null;
            if (colony == null || !Nations.governs(player, colony)) continue;
            // An officer elsewhere still speaks first for the colony they own.
            if (colony.getPermissions().getOwner().equals(player.getUUID())) return nation;
            if (found == null) found = nation;
        }
        return found;
    }

    private static List<ServerPlayer> governors(MinecraftServer server, IColony colony) {
        return server.getPlayerList().getPlayers().stream().filter(p -> Nations.governs(p, colony)).toList();
    }

    private static @Nullable KingdomWar challengeTo(ServerPlayer player, NationData data) {
        for (KingdomWar war : data.wars) {
            IColony colony = colonyOf(data, war, 1);
            if (war.state == KingdomWar.CHALLENGED && colony != null && Nations.governs(player, colony)) return war;
        }
        return null;
    }

    private static @Nullable IColony colonyOf(NationData data, KingdomWar war, int side) {
        Nation nation = data.world.nations.get(war.sides[side]);
        return nation == null ? null : Nations.colony(nation);
    }

    private static String name(NationData data, KingdomWar war, int side) {
        Nation nation = data.world.nations.get(war.sides[side]);
        return nation == null ? "?" : nation.name;
    }

    private static boolean belongs(ServerPlayer player, IColony colony) {
        return colony.getPermissions().hasPermission(player, Action.PLACE_BLOCKS);
    }

    /** 0 or 1, or -1 for someone who belongs to neither side, or to both. */
    private static int side(ServerPlayer player, NationData data, KingdomWar war) {
        IColony first = colonyOf(data, war, 0);
        IColony second = colonyOf(data, war, 1);
        if (first == null || second == null) return -1;
        // The owner of one side fights for it, whatever friends they have on the other.
        if (first.getPermissions().getOwner().equals(player.getUUID())) return 0;
        if (second.getPermissions().getOwner().equals(player.getUUID())) return 1;
        boolean a = belongs(player, first);
        boolean b = belongs(player, second);
        return a == b ? -1 : a ? 0 : 1;
    }

    /** The war being fought between these two people right now. */
    private static @Nullable KingdomWar between(ServerPlayer a, ServerPlayer b, NationData data) {
        for (KingdomWar war : data.wars) {
            if (!war.isFighting(now(a.server))) continue;
            int sideA = side(a, data, war);
            int sideB = side(b, data, war);
            if (sideA >= 0 && sideB >= 0 && sideA != sideB) return war;
        }
        return null;
    }
}
