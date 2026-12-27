package io.github.felipebfranco.soberania.companheiros;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.felipebfranco.soberania.companheiros.entity.Companion;
import io.github.felipebfranco.soberania.companheiros.entity.Guardian;
import io.github.felipebfranco.soberania.companheiros.entity.LightShield;
import io.github.felipebfranco.soberania.companheiros.entity.Mount;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /companheiros}, for admins and for tests from the console. Answers in plain text, readable over RCON. */
public final class CompanionCommand {
    private CompanionCommand() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("companheiros").requires(source -> source.hasPermission(2))
            .then(Commands.literal("ver").then(Commands.argument("bichos", EntityArgument.entities()).executes(CompanionCommand::show)))
            .then(Commands.literal("ataque").then(Commands.argument("guardiao", EntityArgument.entity())
                .executes(context -> attack(context, null))
                .then(Commands.argument("alvo", EntityArgument.entity()).executes(context -> attack(context, EntityArgument.getEntity(context, "alvo"))))))
            .then(Commands.literal("escudo").then(Commands.argument("guardiao", EntityArgument.entity())
                .executes(context -> shield(context, null))
                .then(Commands.argument("protegido", EntityArgument.entity()).executes(context -> shield(context, EntityArgument.getEntity(context, "protegido")))))));
    }

    private static int show(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int count = 0;
        for (Entity entity : EntityArgument.getEntities(context, "bichos")) {
            if (!(entity instanceof Companion pet)) continue;
            count++;
            StringBuilder line = new StringBuilder(pet.species().id())
                .append(" id=").append(pet.getUUID())
                .append(" vida=").append(pet.getHealth()).append('/').append(pet.getMaxHealth())
                .append(" dono=").append(pet.getOwnerUUID() == null ? "ninguem" : pet.getOwnerUUID())
                .append(" ordem_de_sentar=").append(pet.isOrderedToSit())
                .append(" sentado=").append(pet.isInSittingPose())
                .append(" filhote=").append(pet.isBaby())
                .append(" coleira=").append(pet.collar().getName());
            if (pet instanceof Mount mount) line.append(" selado=").append(mount.isSaddled()).append(" montado=").append(mount.isVehicle());
            if (pet instanceof Guardian guardian) {
                line.append(" alvo=").append(guardian.getTarget() == null ? "nenhum" : guardian.getTarget().getUUID())
                    .append(" recarga_das_espadas=").append(guardian.bladeCooldown())
                    .append(" recarga_do_escudo=").append(guardian.shieldCooldown());
            }
            context.getSource().sendSuccess(() -> Component.literal(line.toString()), false);
        }
        if (count == 0) context.getSource().sendFailure(Component.literal("Nenhum companheiro entre eles."));
        return count;
    }

    /** Ignores the recharge, but not who the blades spare. */
    private static int attack(CommandContext<CommandSourceStack> context, Entity chosen) throws CommandSyntaxException {
        Guardian guardian = guardian(context);
        if (guardian == null) return 0;
        LivingEntity target = chosen instanceof LivingEntity living ? living : chosen == null ? guardian.nearestEnemy() : null;
        if (target == null) return fail(context, "Sem alvo: nenhum monstro a até 16 blocos do guardião.");
        if (!guardian.canAttack(target)) return fail(context, "O guardião não ataca esse alvo: é amigo do dono ou não pode ser ferido.");
        int blades = guardian.throwBlades(target);
        context.getSource().sendSuccess(() -> Component.literal(blades + " espadas contra " + target.getScoreboardName()), true);
        return blades;
    }

    private static int shield(CommandContext<CommandSourceStack> context, Entity chosen) throws CommandSyntaxException {
        Guardian guardian = guardian(context);
        if (guardian == null) return 0;
        LivingEntity body = chosen instanceof LivingEntity living ? living : chosen == null ? guardian.getOwner() : null;
        if (body == null) return fail(context, "Sem quem proteger: o dono não está neste mundo.");
        if (body.level() != guardian.level()) return fail(context, "Os dois precisam estar na mesma dimensão.");
        LightShield shield = guardian.raiseShield(body);
        if (shield == null) return fail(context, "O escudo está desligado na configuração.");
        context.getSource().sendSuccess(() -> Component.literal("escudo de " + shield.pool() + " em " + body.getScoreboardName()), true);
        return 1;
    }

    private static Guardian guardian(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if (EntityArgument.getEntity(context, "guardiao") instanceof Guardian guardian) return guardian;
        fail(context, "Esse bicho não é um guardião.");
        return null;
    }

    private static int fail(CommandContext<CommandSourceStack> context, String why) {
        context.getSource().sendFailure(Component.literal(why));
        return 0;
    }
}
