package io.github.felipebfranco.soberania.bridge.nations;

import com.minecolonies.api.colony.IColony;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.felipebfranco.soberania.bridge.nations.core.Nation;
import io.github.felipebfranco.soberania.bridge.nations.core.News;
import io.github.felipebfranco.soberania.bridge.nations.core.Words;
import io.github.felipebfranco.soberania.bridge.npc.NpcDialogue;
import io.github.felipebfranco.soberania.bridge.npc.NpcDialogue.Choice;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Whoever founded a colony picks the title they rule by: in the chat when it is founded, with the Emperor, or with {@code /soberania governo}. */
public final class Governments {
    private Governments() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("soberania").then(Commands.literal("governo").executes(Governments::show)
            .then(Commands.argument("titulo", StringArgumentType.greedyString())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Government.values()).flatMap(g -> g.titles.stream()), builder))
                .executes(Governments::choose))));
    }

    private static int show(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (ownedBy(player).isEmpty()) return fail(context);
        offer(player);
        return 1;
    }

    private static int choose(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String wanted = StringArgumentType.getString(context, "titulo").trim();
        String title = Arrays.stream(Government.values()).flatMap(g -> g.titles.stream()).filter(t -> t.equalsIgnoreCase(wanted)).findFirst().orElse(null);
        if (title == null) {
            context.getSource().sendFailure(Component.literal("Não conheço esse título. Use /soberania governo para ver a lista."));
            return 0;
        }
        return crown(player, title) ? 1 : fail(context);
    }

    private static int fail(CommandContext<CommandSourceStack> context) {
        context.getSource().sendFailure(Component.literal("Só quem fundou uma colônia escolhe o governo dela."));
        return 0;
    }

    /** The whole list, ready to click. */
    static void offer(ServerPlayer player) {
        MutableComponent line = Nations.prefix().append(Component.literal("Como você quer governar? É só o nome: nenhum é mais forte que o outro.").withStyle(ChatFormatting.YELLOW));
        for (Government government : Government.values()) {
            line.append("\n ").append(Component.literal(government.label + ": ").withStyle(ChatFormatting.GRAY));
            for (String title : government.titles) {
                line.append(Component.literal("[" + title + "]").withStyle(style -> style.withColor(ChatFormatting.GREEN)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/soberania governo " + title)))).append(" ");
            }
        }
        player.sendSystemMessage(line);
    }

    /** The same choice, made face to face. */
    public static void talk(ServerPlayer player, SoberaniaNpc npc) {
        if (ownedBy(player).isEmpty()) {
            NpcDialogue.showChoices(player, npc, "Primeiro o povo, depois o título. Funde a sua colônia e volte: a gente escolhe um nome que caiba na porta.", List.of());
            return;
        }
        List<Choice> choices = new ArrayList<>();
        for (Government government : Government.values()) choices.add(new Choice(government.label + ".", (p, n) -> titles(p, n, government)));
        choices.add(Choice.close("Preciso pensar."));
        NpcDialogue.showChoices(player, npc, "Cada um governa como sabe. Eu escolhi a tecnocracia porque máquina não puxa saco. E você?", choices);
    }

    private static void titles(ServerPlayer player, SoberaniaNpc npc, Government government) {
        List<Choice> choices = new ArrayList<>();
        for (String title : government.titles) {
            choices.add(new Choice(title + ".", (p, n) -> NpcDialogue.showChoices(p, n, crown(p, title)
                ? "Então está dito, " + title + " {player}. Mande fazer o carimbo." : "Sem povo não há título. Volte quando tiver um.", List.of())));
        }
        choices.add(new Choice("Deixe eu ver os outros.", Governments::talk));
        NpcDialogue.showChoices(player, npc, government.label + ". E como vão chamar você?", choices);
    }

    private static boolean crown(ServerPlayer player, String title) {
        List<Nation> owned = ownedBy(player);
        NationData data = NationData.of(player.server);
        for (Nation nation : owned) {
            if (nation.title.equals(title)) continue;
            nation.title = title;
            News news = new News(data.world.day, 2, nation.name + " agora é " + article(Government.of(title)) + ", sob o governo " + Words.of(title) + " " + player.getGameProfile().getName() + ".");
            data.world.chronicle.add(news);
            Nations.tell(player.server, List.of(news));
            data.setDirty();
        }
        return !owned.isEmpty();
    }

    private static String article(Government government) {
        String name = government.label.toLowerCase(java.util.Locale.ROOT);
        return (name.endsWith("a") ? "uma " : "um ") + name;
    }

    private static List<Nation> ownedBy(ServerPlayer player) {
        return NationData.of(player.server).world.nations.values().stream().filter(Nation::isPlayer).filter(n -> isOwner(player, Nations.colony(n))).toList();
    }

    static boolean isOwner(ServerPlayer player, IColony colony) {
        return colony != null && player.getUUID().equals(colony.getPermissions().getOwner());
    }

    /** "Imperatriz Fulana", or only the name while no title was chosen. */
    static String ruler(Nation nation, IColony colony) {
        String name = colony.getPermissions().getOwnerName();
        return nation.title.isEmpty() ? name : nation.title + " " + name;
    }
}
