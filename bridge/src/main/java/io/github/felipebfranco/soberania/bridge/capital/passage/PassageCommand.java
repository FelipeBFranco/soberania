package io.github.felipebfranco.soberania.bridge.capital.passage;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /soberania imperio}, or {@code /soberania imperio teleporte}: takes whoever says it to the capital. For every player. */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID)
public final class PassageCommand {
    private PassageCommand() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("soberania").then(Commands.literal("imperio").executes(PassageCommand::go)
            .then(Commands.literal("teleporte").executes(PassageCommand::go))));
    }

    private static int go(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String no = Passage.open(context.getSource().getPlayerOrException());
        if (no == null) return 1;
        context.getSource().sendFailure(Component.literal(no));
        return 0;
    }
}
