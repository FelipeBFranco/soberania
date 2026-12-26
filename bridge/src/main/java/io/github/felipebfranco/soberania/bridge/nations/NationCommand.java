package io.github.felipebfranco.soberania.bridge.nations;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

/** {@code /soberania mundo} opens the world's screen; {@code /soberania mundo passar <dias>} is for testing. */
public final class NationCommand {
    private NationCommand() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("soberania").then(Commands.literal("mundo").executes(NationCommand::show)
            .then(Commands.literal("passar").requires(s -> s.hasPermission(3))
                .then(Commands.argument("dias", IntegerArgumentType.integer(1, 200)).executes(NationCommand::skip)))));
    }

    private static int show(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        WorldView.show(context.getSource().getPlayerOrException());
        return 1;
    }

    private static int skip(CommandContext<CommandSourceStack> context) {
        int days = IntegerArgumentType.getInteger(context, "dias");
        NationData data = NationData.of(context.getSource().getServer());
        for (int i = 0; i < days; i++) Nations.step(context.getSource().getServer(), data);
        context.getSource().sendSuccess(() -> Component.literal("Passaram " + days + " dias para os reinos. O relógio do jogo não mudou."), true);
        return days;
    }
}
