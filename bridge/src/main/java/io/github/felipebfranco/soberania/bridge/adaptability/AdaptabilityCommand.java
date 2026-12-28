package io.github.felipebfranco.soberania.bridge.adaptability;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.compat.AdaptabilityWatch;
import io.github.felipebfranco.soberania.bridge.compat.Adaptation;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** {@code /soberania adaptabilidade}: what the player learned and absorbed. The rest of it is for whoever runs the server. */
public final class AdaptabilityCommand {
    private AdaptabilityCommand() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(AdaptabilityCommand::onRegisterCommands);
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("soberania").then(Commands.literal("adaptabilidade")
            .executes(context -> say(context, state(context.getSource().getPlayerOrException())))
            .then(Commands.literal("medir").requires(source -> source.hasPermission(4)).executes(AdaptabilityCommand::measure))
            .then(Commands.argument("jogador", EntityArgument.player()).requires(source -> source.hasPermission(2))
                .executes(context -> say(context, state(player(context))))
                .then(Commands.literal("prova").executes(context -> say(context, AdaptabilityProof.run(player(context)))))
                .then(Commands.literal("esquecer")
                    .then(Commands.literal("adaptado").executes(context -> {
                        Adaptation.forget(player(context));
                        return say(context, List.of(Component.literal("O que foi adaptado foi esquecido. O absorvido continua.")));
                    }))
                    .then(Commands.literal("absorvido").executes(context -> {
                        Absorption.forget(player(context));
                        return say(context, List.of(Component.literal("Os atributos absorvidos foram tirados. As habilidades aprendidas continuam.")));
                    }))))));
    }

    private static ServerPlayer player(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return EntityArgument.getPlayer(context, "jogador");
    }

    private static int say(CommandContext<CommandSourceStack> context, List<Component> lines) {
        for (Component line : lines) context.getSource().sendSuccess(() -> line, false);
        return 1;
    }

    private static List<Component> state(ServerPlayer player) {
        if (!AdaptabilityWatch.has(player)) return List.of(Component.literal("Você precisa da habilidade Adaptabilidade."));
        CompoundTag learned = Adaptation.learned(player);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Adaptabilidade " + (AdaptabilityWatch.isOn(player) ? "ligada" : "desligada")
            + (AdaptabilityWatch.isMastered(player) ? ", dominada." : ".")).withStyle(ChatFormatting.GOLD));
        int complete = 0, halfway = 0;
        for (String book : learned.getAllKeys()) {
            for (String what : learned.getCompound(book).getAllKeys()) {
                if (Lessons.knows(learned, book, what)) complete++;
                else halfway++;
            }
        }
        lines.add(Component.literal("Adaptações completas: " + complete + ". Pela metade: " + halfway + ". Só a morte apaga."));
        List<String> places = new ArrayList<>();
        for (Place place : Place.values()) if (Surroundings.isEnabled(place) && Adaptation.knows(player, place)) places.add(place.title());
        if (!places.isEmpty()) lines.add(Component.literal("Ambientes: " + String.join(", ", places) + ".").withStyle(ChatFormatting.AQUA));
        lines.addAll(Absorption.describe(player));
        return lines;
    }

    private static int measure(CommandContext<CommandSourceStack> context) {
        // Bosses too come to the world for an instant, and some of them strike at once.
        if (context.getSource().getServer().getPlayerCount() > 0) {
            context.getSource().sendFailure(Component.literal("Só com o servidor vazio: isto traz ao mundo, por um instante, uma criatura de cada espécie."));
            return 0;
        }
        try {
            return say(context, AbsorbMeasure.run(context.getSource().getLevel()));
        } catch (IOException e) {
            SoberaniaBridge.LOG.warn("Could not write the measure of what Adaptability absorbs", e);
            context.getSource().sendFailure(Component.literal("Não consegui gravar a medida: veja o registro do servidor."));
            return 0;
        }
    }
}
