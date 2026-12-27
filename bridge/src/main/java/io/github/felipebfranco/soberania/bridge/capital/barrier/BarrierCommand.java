package io.github.felipebfranco.soberania.bridge.capital.barrier;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.synchronization.SuggestionProviders;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.stream.Collectors;

/** {@code /soberania barreira estado | testar <type> [dentro | meu] | flecha [rapida | orfa] | disparo <type> | julgar <who>}, for operators and the console. */
public final class BarrierCommand {
    private static final int MOST_LISTED = 8;

    private BarrierCommand() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        CommandBuildContext registries = event.getBuildContext();
        event.getDispatcher().register(Commands.literal("soberania").then(Commands.literal("barreira").requires(s -> s.hasPermission(2))
            .then(Commands.literal("estado").executes(BarrierCommand::state))
            .then(Commands.literal("flecha").executes(context -> shoot(context, EntityType.ARROW, 1.2F, false))
                .then(Commands.literal("rapida").executes(context -> shoot(context, EntityType.ARROW, 3, false)))
                .then(Commands.literal("orfa").executes(context -> shoot(context, EntityType.ARROW, 1.2F, true))))
            .then(Commands.literal("disparo").then(Commands.argument("tipo", ResourceArgument.resource(registries, Registries.ENTITY_TYPE))
                .suggests(SuggestionProviders.SUMMONABLE_ENTITIES)
                .executes(context -> shoot(context, ResourceArgument.getEntityType(context, "tipo").value(), 3, false))))
            .then(Commands.literal("julgar").then(Commands.argument("quem", EntityArgument.entity()).executes(BarrierCommand::judge)))
            .then(Commands.literal("testar").then(Commands.argument("tipo", ResourceArgument.resource(registries, Registries.ENTITY_TYPE))
                .suggests(SuggestionProviders.SUMMONABLE_ENTITIES)
                .executes(context -> test(context, BarrierTrial.Way.OUTSIDE))
                .then(Commands.literal("dentro").executes(context -> test(context, BarrierTrial.Way.INSIDE)))
                .then(Commands.literal("meu").executes(context -> test(context, BarrierTrial.Way.MINE)))))));
    }

    private static int state(CommandContext<CommandSourceStack> context) {
        BarrierBox walls = Barrier.level() == null ? null : Barrier.in(Barrier.level());
        if (walls == null) return fail(context, BridgeConfig.BARRIER.get() ? "Sem barreira: este mundo não tem uma capital de pé." : "A barreira está desligada em soberania_bridge-common.toml.");
        int all = Barrier.BURNT.values().stream().mapToInt(Integer::intValue).sum();
        String who = Barrier.BURNT.entrySet().stream().sorted(Map.Entry.<net.minecraft.resources.ResourceLocation, Integer>comparingByValue().reversed())
            .limit(MOST_LISTED).map(entry -> entry.getKey() + " " + entry.getValue()).collect(Collectors.joining(", "));
        return say(context, String.format("Barreira de pé, de %d %d a %d %d (%d blocos para fora da muralha). Vigiando %d perto das paredes, %d se desfazendo agora. Desde que o servidor ligou: %d vaporizadas%s e %d disparos apagados.",
            (int) walls.minX(), (int) walls.minZ(), (int) walls.maxX() - 1, (int) walls.maxZ() - 1, BridgeConfig.BARRIER_GAP.get(),
            Barrier.watched(), Barrier.vanishing(), all, who.isEmpty() ? "" : " (" + who + ")", Barrier.shotsStopped));
    }

    private static int test(CommandContext<CommandSourceStack> context, BarrierTrial.Way way) throws CommandSyntaxException {
        return begun(context, BarrierTrial.start(context.getSource(), ResourceArgument.getEntityType(context, "tipo").value(), way));
    }

    private static int shoot(CommandContext<CommandSourceStack> context, EntityType<?> type, float speed, boolean orphan) {
        return begun(context, BarrierTrial.shoot(context.getSource(), type, speed, orphan));
    }

    private static int begun(CommandContext<CommandSourceStack> context, @Nullable String wrong) {
        return wrong != null ? fail(context, wrong) : say(context, "A caminho da barreira. O resultado sai em até 7 segundos.");
    }

    private static int judge(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Entity who = EntityArgument.getEntity(context, "quem");
        if (!(who instanceof LivingEntity creature)) return fail(context, "Isso não é uma criatura.");
        MalignRule.Verdict verdict = BarrierJudge.judge(creature, true);
        return say(context, who.getName().getString() + (verdict.malign ? ": seria VAPORIZADA, porque " : ": passaria, porque ") + verdict.why + ".");
    }

    private static int say(CommandContext<CommandSourceStack> context, String text) {
        context.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> context, String text) {
        context.getSource().sendFailure(Component.literal(text));
        return 0;
    }
}
