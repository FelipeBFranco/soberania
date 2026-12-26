package io.github.felipebfranco.soberania.bridge.shadow;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.SoberaniaContent;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.synchronization.SuggestionProviders;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/** {@code /soberania sombras}: everything about the Shadow Tamer that can be tried from the console, with the answer in words. */
public final class ShadowCommand {
    private ShadowCommand() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        CommandBuildContext build = event.getBuildContext();
        event.getDispatcher().register(Commands.literal("soberania").then(Commands.literal("sombras").requires(s -> s.hasPermission(2))
            .then(Commands.argument("jogador", EntityArgument.player())
                .then(Commands.literal("dar").executes(ShadowCommand::give))
                .then(Commands.literal("tirar").executes(ShadowCommand::take))
                .then(Commands.literal("estado").executes(ShadowCommand::state))
                .then(Commands.literal("colecao").executes(ShadowCommand::collection))
                .then(Commands.literal("abrir").executes(c -> done(c, player -> Legions.open(player), "A Legião das Sombras foi aberta na tela dele.")))
                .then(Commands.literal("colecionar").then(creature(build).executes(ShadowCommand::collect)))
                .then(Commands.literal("espaco").then(slot()
                    .then(Commands.literal("vazio").executes(c -> assign(c, null)))
                    .then(creature(build).executes(c -> assign(c, ResourceArgument.getSummonableEntityType(c, "tipo").key().location())))))
                .then(Commands.literal("escolher").then(slot().executes(c -> answer(c, Legions.choose(player(c), index(c)), "Espaço " + (index(c) + 1) + " escolhido."))))
                .then(Commands.literal("invocar").executes(c -> answer(c, Legions.callAll(player(c)), "Todas as que podem estão vindo."))
                    .then(slot().executes(c -> answer(c, Legions.summon(player(c), index(c)), "A sombra do espaço " + (index(c) + 1) + " saiu."))))
                .then(Commands.literal("recolher").executes(c -> say(c, Legions.recall(player(c)) + " sombras recolhidas."))
                    .then(slot().executes(c -> Legions.recall(player(c), index(c)) ? say(c, "Recolhida.") : fail(c, "Não há sombra desse espaço em campo."))))
                .then(Commands.literal("zerar").executes(c -> done(c, Legions::reset, "Recargas e espaços presos zerados, sombras com a vida cheia.")))
                .then(Commands.literal("dano").then(Commands.argument("valor", FloatArgumentType.floatArg(0)).executes(ShadowCommand::hurt)))
                .then(Commands.literal("matar").then(slot()
                    .executes(c -> Legions.kill(player(c), index(c)) ? say(c, "A sombra caiu, como em combate.") : fail(c, "Não há sombra desse espaço em campo."))))
                .then(Commands.literal("paz").executes(c -> done(c, Legions::makePeace, "Nenhum inimigo marcado.")))
                .then(Commands.literal("relacao").then(Commands.argument("quem", EntityArgument.entity()).executes(ShadowCommand::relation)))
                .then(Commands.literal("aliado").then(Commands.argument("quem", EntityArgument.entity()).executes(ShadowCommand::pretend)))
                .then(Commands.literal("prova").executes(ShadowCommand::prove))
                .then(Commands.literal("maestria").then(Commands.argument("valor", DoubleArgumentType.doubleArg(0)).executes(ShadowCommand::mastery))))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ?> creature(CommandBuildContext build) {
        return Commands.argument("tipo", ResourceArgument.resource(build, Registries.ENTITY_TYPE)).suggests(SuggestionProviders.SUMMONABLE_ENTITIES);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> slot() {
        return Commands.argument("espaco", IntegerArgumentType.integer(1, ShadowRules.MAX_SLOTS));
    }

    private static int index(CommandContext<CommandSourceStack> context) {
        return IntegerArgumentType.getInteger(context, "espaco") - 1;
    }

    private static ServerPlayer player(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return EntityArgument.getPlayer(context, "jogador");
    }

    private static int give(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        if (Legions.skillOf(player) != null) return fail(context, "Ele já tem o Domador das Sombras.");
        ManasSkillInstance skill = SoberaniaContent.SHADOW_TAMER.get().createDefaultInstance();
        // Mysticism turns down a unique skill that costs nothing of the soul, unless it says it is a gift.
        CompoundTag tag = skill.getOrCreateTag();
        for (String mark : List.of("NoSoulEnergyCost", "NoMagiculeCost", "GiftedInstance")) tag.putBoolean(mark, true);
        skill.setMastery(Math.max(0, skill.getMastery()));
        SkillAPI.getSkillsFrom(player).learnSkill(skill);
        if (Legions.skillOf(player) == null) return fail(context, "Outro mod recusou a habilidade.");
        Legions.refresh(player);
        return say(context, player.getGameProfile().getName() + " agora tem o Domador das Sombras.");
    }

    private static int take(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        if (Legions.skillOf(player) == null) return fail(context, "Ele não tem o Domador das Sombras.");
        SkillAPI.getSkillsFrom(player).forgetSkill(SoberaniaContent.SHADOW_TAMER.get());
        Legions.dismiss(player);
        return say(context, "O Domador das Sombras foi tirado. A coleção fica guardada.");
    }

    private static int state(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        for (Component line : Legions.describe(player(context))) context.getSource().sendSuccess(() -> line, false);
        return 1;
    }

    private static int collection(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        List<Shadow> known = Legions.known(player(context)).stream().sorted(Comparator.comparing(shadow -> shadow.type().toString())).toList();
        say(context, known.size() + " criaturas na coleção.");
        for (Shadow shadow : known) {
            say(context, String.format("%s | vida %.1f, golpe %.1f, EP %.0f, mortes %d, atributos %d, aparência %d dados%s", shadow.type(), shadow.life(), shadow.blow(),
                shadow.ep(), shadow.kills(), shadow.attributes().size(), shadow.look().size(), shadow.boss() ? ", CHEFE" : ""));
        }
        return known.size();
    }

    /** Brings one to life for an instant, so that every mod gives it what it gives to any other, and keeps its shadow. */
    private static int collect(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        if (Legions.skillOf(player) == null) return fail(context, "Ele não tem o Domador das Sombras.");
        EntityType<?> type = ResourceArgument.getSummonableEntityType(context, "tipo").value();
        ServerLevel level = player.serverLevel();
        try {
            if (!(type.create(level) instanceof Mob mob)) return fail(context, "Isso não é uma criatura.");
            if (!Shadow.accepts(mob)) return fail(context, "Essa criatura não pode virar sombra.");
            mob.moveTo(player.getX(), player.getY(), player.getZ(), 0, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(player.blockPosition()), MobSpawnType.COMMAND, null);
            level.addFreshEntity(mob);
            boolean kept = Legions.addForTest(player, mob);
            mob.discard();
            if (!kept) return fail(context, "A coleção não aceitou.");
        } catch (RuntimeException | LinkageError e) {
            SoberaniaBridge.LOG.warn("{} could not be collected", type, e);
            return fail(context, "A criatura falhou ao nascer. Veja o registro do servidor.");
        }
        return say(context, type.getDescription().getString() + " entrou na coleção.");
    }

    private static int assign(CommandContext<CommandSourceStack> context, @Nullable ResourceLocation type) throws CommandSyntaxException {
        return answer(context, Legions.assign(player(context), index(context), type), "Espaço " + (index(context) + 1) + ": " + (type == null ? "vazio" : type) + ".");
    }

    /** A plain hit that armor does not stop, shared as any other. */
    private static int hurt(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        float before = player.getHealth() + player.getAbsorptionAmount();
        player.invulnerableTime = 0;
        boolean landed = player.hurt(player.damageSources().generic(), FloatArgumentType.getFloat(context, "valor"));
        float after = player.getHealth() + player.getAbsorptionAmount();
        if (!landed) return fail(context, "O dano não pegou (criativo, invulnerável ou outro mod).");
        return say(context, String.format("Vida do portador: %.2f -> %.2f (sentiu %.2f).", before, after, before - after));
    }

    private static int relation(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Component line = ShadowTies.explain(player(context).getUUID(), EntityArgument.getEntity(context, "quem"));
        context.getSource().sendSuccess(() -> line, false);
        return 1;
    }

    /** As if it belonged to somebody of the bearer's group, so that nobody else has to be there. Until the server stops. */
    private static int pretend(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Entity who = EntityArgument.getEntity(context, "quem");
        if (who instanceof ServerPlayer) return fail(context, "Um jogador só vira aliado pelo time do FTB ou pelo grupo da guilda.");
        return say(context, who.getName().getString() + (ShadowTies.pretend(who) ? " agora é de um aliado de mentira." : " não é mais do aliado de mentira."));
    }

    private static int prove(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        List<String> lines = ShadowProof.run(player(context));
        for (String line : lines) say(context, line);
        return lines.size();
    }

    private static int mastery(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        ManasSkillInstance skill = Legions.skillOf(player);
        if (skill == null) return fail(context, "Ele não tem o Domador das Sombras.");
        skill.setMastery(Math.min(skill.getMaxMastery(), DoubleArgumentType.getDouble(context, "valor")));
        skill.markDirty();
        SkillAPI.getSkillsFrom(player).markDirty();
        Legions.refresh(player);
        return say(context, "Maestria " + skill.getMastery() + " de " + skill.getMaxMastery() + ", " + Legions.slotsOf(player) + " espaços.");
    }

    private interface OnPlayer {
        void run(ServerPlayer player);
    }

    private static int done(CommandContext<CommandSourceStack> context, OnPlayer what, String text) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        if (Legions.skillOf(player) == null) return fail(context, "Ele não tem o Domador das Sombras.");
        what.run(player);
        return say(context, text);
    }

    private static int answer(CommandContext<CommandSourceStack> context, @Nullable Component why, String done) {
        if (why == null) return say(context, done);
        context.getSource().sendFailure(why);
        return 0;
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
