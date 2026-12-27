package io.github.felipebfranco.soberania.bridge.capital;

import com.mojang.brigadier.context.CommandContext;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.io.IOException;

/** {@code /soberania capital onde | recolar | consertar | fundar | proteger}. All but the first need operator rights. */
public final class CapitalCommand {
    private CapitalCommand() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("soberania").then(Commands.literal("capital")
            .then(Commands.literal("onde").executes(CapitalCommand::where))
            .then(Commands.literal("recolar").requires(s -> s.hasPermission(3)).executes(CapitalCommand::repaste))
            .then(Commands.literal("consertar").requires(s -> s.hasPermission(3)).executes(CapitalCommand::repair))
            .then(Commands.literal("proteger").requires(s -> s.hasPermission(3)).executes(CapitalCommand::protect))
            .then(Commands.literal("fundar").requires(s -> s.hasPermission(3)).executes(CapitalCommand::found))));
    }

    private static int where(CommandContext<CommandSourceStack> context) {
        BlockPos center = CapitalData.of(context.getSource().getServer()).center();
        if (center == null) return fail(context, "Este mundo não tem capital.");
        return say(context, "A capital fica em " + center.toShortString() + ".");
    }

    private static int repaste(CommandContext<CommandSourceStack> context) {
        if (!CapitalData.of(context.getSource().getServer()).isPlanned()) return fail(context, "Este mundo não tem capital.");
        return build(context, "A capital foi refeita. O que havia dentro dos muros foi trocado pelo original.");
    }

    /** Goes over the city again, swapping only what is still as an older version left it. */
    private static int repair(CommandContext<CommandSourceStack> context) {
        if (!CapitalData.of(context.getSource().getServer()).isBuilt()) return fail(context, "Este mundo não tem capital.");
        CapitalEvents.update(context.getSource().getServer(), true);
        return say(context, "A capital está sendo consertada. O resultado sai no registro do servidor.");
    }

    /** For worlds older than the capital: builds it around the player, over whatever is there. */
    private static int found(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (CapitalData.of(source.getServer()).isPlanned()) return fail(context, "Este mundo já tem capital.");
        if (source.getLevel().dimension() != Level.OVERWORLD) return fail(context, "A capital só pode ficar no mundo normal.");
        try {
            CapitalEvents.plan(source.getServer(), CapitalPlan.load(source.registryAccess()), BlockPos.containing(source.getPosition()));
        } catch (IOException e) {
            SoberaniaBridge.LOG.error("The capital's plan could not be read", e);
            return fail(context, "Não consegui ler a planta da capital.");
        }
        return build(context, "A capital foi erguida aqui.");
    }

    private static int protect(CommandContext<CommandSourceStack> context) {
        return CapitalProtection.apply(context.getSource().getServer()) ? say(context, "A capital está protegida.") : fail(context, "Não consegui proteger a capital. Veja o registro do servidor.");
    }

    private static int build(CommandContext<CommandSourceStack> context, String done) {
        try {
            CapitalEvents.build(context.getSource().getServer());
            return say(context, done);
        } catch (IOException | RuntimeException e) {
            SoberaniaBridge.LOG.error("The capital could not be built", e);
            return fail(context, "A colagem falhou. Veja o registro do servidor.");
        }
    }

    private static int say(CommandContext<CommandSourceStack> context, String text) {
        context.getSource().sendSuccess(() -> Component.literal(text), true);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> context, String text) {
        context.getSource().sendFailure(Component.literal(text));
        return 0;
    }
}
