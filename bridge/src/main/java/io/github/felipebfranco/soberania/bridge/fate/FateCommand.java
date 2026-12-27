package io.github.felipebfranco.soberania.bridge.fate;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.felipebfranco.soberania.bridge.SoberaniaContent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;

/** {@code /soberania destino}: what the tome of fate may give, and opening one from the console. */
public final class FateCommand {
    private FateCommand() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("soberania").then(Commands.literal("destino").requires(s -> s.hasPermission(2))
            .then(Commands.argument("jogador", EntityArgument.player())
                .then(Commands.literal("lista").executes(FateCommand::list))
                .then(Commands.literal("sortear").executes(FateCommand::draw)))));
    }

    private static int list(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        List<String> left = Fate.candidates(EntityArgument.getPlayer(context, "jogador"), List.of());
        context.getSource().sendSuccess(() -> Component.literal(left.size() + " habilidades ainda podem sair: " + String.join(", ", left)), false);
        return left.size();
    }

    private static int draw(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "jogador");
        ItemStack tome = new ItemStack(SoberaniaContent.FATE_TOME.get());
        String given = FateTome.open(player, tome);
        if (given == null) {
            context.getSource().sendFailure(Component.literal("Nada foi entregue. O livro ficou inteiro: " + !tome.isEmpty()));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.literal(player.getGameProfile().getName() + " recebeu " + given), false);
        return 1;
    }
}
