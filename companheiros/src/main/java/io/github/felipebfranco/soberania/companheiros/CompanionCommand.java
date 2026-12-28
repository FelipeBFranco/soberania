package io.github.felipebfranco.soberania.companheiros;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.felipebfranco.soberania.companheiros.entity.Companion;
import io.github.felipebfranco.soberania.companheiros.entity.Guardian;
import io.github.felipebfranco.soberania.companheiros.entity.LightShield;
import io.github.felipebfranco.soberania.companheiros.entity.Mount;
import io.github.felipebfranco.soberania.companheiros.entity.Species;
import io.github.felipebfranco.soberania.companheiros.entity.SunBoss;
import io.github.felipebfranco.soberania.companheiros.fight.SunMove;
import io.github.felipebfranco.soberania.companheiros.fight.SunRules;
import io.github.felipebfranco.soberania.companheiros.temple.SunAltarEntity;
import io.github.felipebfranco.soberania.companheiros.wild.Meetings;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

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
                .then(Commands.argument("protegido", EntityArgument.entity()).executes(context -> shield(context, EntityArgument.getEntity(context, "protegido"))))))
            .then(Commands.literal("golpe").then(Commands.argument("bicho", EntityArgument.entity())
                .then(Commands.argument("alvo", EntityArgument.entity()).executes(CompanionCommand::strike))))
            .then(Commands.literal("atacaria").then(Commands.argument("bicho", EntityArgument.entity())
                .then(Commands.argument("alvo", EntityArgument.entity()).executes(CompanionCommand::would))))
            .then(Commands.literal("desmaiar").then(Commands.argument("bicho", EntityArgument.entity()).executes(CompanionCommand::faint)))
            .then(Commands.literal("encontro").then(Commands.argument("jogador", EntityArgument.player())
                .executes(CompanionCommand::meetingState)
                .then(Commands.literal("agora").executes(CompanionCommand::meetNow))))
            .then(Commands.literal("moradas").executes(CompanionCommand::homes))
            .then(chief()));
    }

    // ---- fighting and meeting

    @Nullable
    private static Companion pet(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if (EntityArgument.getEntity(context, "bicho") instanceof Companion pet) return pet;
        fail(context, "Esse não é um companheiro.");
        return null;
    }

    private static int strike(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Companion pet = pet(context);
        if (pet == null) return 0;
        if (!(EntityArgument.getEntity(context, "alvo") instanceof LivingEntity target) || !pet.canAttack(target)) return fail(context, "Ele não ataca esse alvo.");
        return pet.strike(target) ? tell(context, pet.species().id() + " solta o golpe dele em " + target.getScoreboardName()) : fail(context, "Ele já está no meio de um golpe.");
    }

    private static int would(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Companion pet = pet(context);
        if (pet == null) return 0;
        Entity target = EntityArgument.getEntity(context, "alvo");
        boolean yes = target instanceof LivingEntity living && pet.canAttack(living);
        return tell(context, pet.species().id() + (yes ? " atacaria " : " nunca ataca ") + target.getScoreboardName());
    }

    private static int faint(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Companion pet = pet(context);
        if (pet == null) return 0;
        pet.faint();
        return tell(context, pet.species().id() + " desmaiou por " + pet.faintSeconds() + " s");
    }

    private static int meetingState(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return tell(context, Meetings.state(EntityArgument.getPlayer(context, "jogador")));
    }

    private static int meetNow(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "jogador");
        Companion found = Meetings.meet(player, player.getLookAngle());
        return found == null ? fail(context, "Nenhum lugar serviu: bioma, chão, ou já há um solto por perto.")
            : tell(context, found.species().id() + " em " + found.blockPosition().toShortString() + ", a " + Math.round(found.distanceTo(player)) + " blocos");
    }

    /** Which biomes of this dimension each one lives in, and how rare it is among the animals that the land is made with. */
    private static int homes(CommandContext<CommandSourceStack> context) {
        Set<Holder<Biome>> biomes = context.getSource().getLevel().getChunkSource().getGenerator().getBiomeSource().possibleBiomes();
        for (Species species : Species.wild()) {
            StringBuilder line = new StringBuilder(species.id()).append(':');
            int count = 0;
            for (Holder<Biome> biome : biomes) {
                if (!biome.is(species.home())) continue;
                count++;
                int ours = 0, all = 0;
                for (MobSpawnSettings.SpawnerData each : biome.value().getMobSettings().getMobs(MobCategory.CREATURE).unwrap()) {
                    all += each.getWeight().asInt();
                    if (each.type == CompanionContent.type(species).get()) ours += each.getWeight().asInt();
                }
                line.append(' ').append(biome.getRegisteredName()).append('=').append(ours).append('/').append(all);
            }
            line.append(" | ").append(count).append(" de ").append(biomes.size()).append(" biomas");
            context.getSource().sendSuccess(() -> Component.literal(line.toString()), false);
        }
        return biomes.size();
    }

    // ---- the Okami of the temple

    /** Acts on the nearest altar, up to 64 blocks from where the command runs. */
    private static LiteralArgumentBuilder<CommandSourceStack> chief() {
        LiteralArgumentBuilder<CommandSourceStack> moves = Commands.literal("golpe");
        for (SunMove move : SunMove.values()) {
            if (move != SunMove.NONE && move != SunMove.ROAR && move != SunMove.LEAP) {
                moves.then(Commands.literal(move.name().toLowerCase(Locale.ROOT)).executes(context -> fighting(context, boss -> boss.force(move) ? "golpe " + move : null)));
            }
        }
        return Commands.literal("chefe")
            .then(Commands.literal("invocar").executes(CompanionCommand::summon))
            .then(Commands.literal("fase").then(Commands.argument("n", IntegerArgumentType.integer(1, SunRules.PHASES)).executes(context -> fighting(context, boss -> {
                boss.toPhase(IntegerArgumentType.getInteger(context, "n"));
                return "fase " + boss.phase();
            }))))
            .then(Commands.literal("vida").then(Commands.argument("n", FloatArgumentType.floatArg(1)).executes(context -> fighting(context, boss -> {
                boss.toLife(FloatArgumentType.getFloat(context, "n"));
                return "vida " + boss.getHealth() + "/" + boss.getMaxHealth() + ", fase " + boss.phase();
            }))))
            .then(Commands.literal("tempo").then(Commands.argument("segundos", IntegerArgumentType.integer(0)).executes(context -> fighting(context, boss -> {
                boss.toSeconds(IntegerArgumentType.getInteger(context, "segundos"));
                return "tempo de luta: " + boss.seconds() + " s";
            }))))
            .then(moves)
            .then(Commands.literal("vencer").executes(CompanionCommand::win))
            .then(Commands.literal("descansar").executes(CompanionCommand::rest))
            .then(Commands.literal("estado").executes(CompanionCommand::state));
    }

    private static SunAltarEntity altar(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        Vec3 here = context.getSource().getPosition();
        ChunkPos middle = new ChunkPos(BlockPos.containing(here));
        SunAltarEntity nearest = null;
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                if (!(level.getChunkSource().getChunkNow(middle.x + x, middle.z + z) instanceof LevelChunk chunk)) continue;
                for (BlockEntity each : chunk.getBlockEntities().values()) {
                    if (each instanceof SunAltarEntity altar && altar.middle().distanceTo(here) <= 64
                        && (nearest == null || altar.middle().distanceTo(here) < nearest.middle().distanceTo(here))) nearest = altar;
                }
            }
        }
        return nearest;
    }

    /** Starts the fight even before the rest is over; without an altar near, puts one where the command runs. */
    private static int summon(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        SunAltarEntity altar = altar(context);
        if (altar == null) {
            BlockPos pos = BlockPos.containing(context.getSource().getPosition());
            if (!level.isLoaded(pos) || !level.getBlockState(pos).canBeReplaced()) return fail(context, "Não há altar a até 64 blocos, nem lugar para um aqui.");
            level.setBlockAndUpdate(pos, CompanionContent.ALTAR.get().defaultBlockState());
            altar = level.getBlockEntity(pos) instanceof SunAltarEntity made ? made : null;
        }
        if (altar == null || !altar.challenge(level, context.getSource().getPlayer())) return fail(context, "Ele já está lutando, ou o lugar não está carregado.");
        return tell(context, "lutando no altar em " + altar.getBlockPos().toShortString() + "; sem jogador na arena, ele volta a dormir em 5 segundos");
    }

    /** The answer is null if the boss refused. */
    private static int fighting(CommandContext<CommandSourceStack> context, Function<SunBoss, String> order) {
        SunAltarEntity altar = altar(context);
        if (altar == null) return fail(context, "Nenhum altar a até 64 blocos.");
        if (altar.boss() == null || altar.boss().mode() != SunBoss.Mode.FIGHTING) return fail(context, "Ele não está lutando. Use /companheiros chefe invocar.");
        String answer = order.apply(altar.boss());
        return answer == null ? fail(context, "Agora não: ele está rugindo.") : tell(context, answer);
    }

    /** Whoever is in the arena counts as having fought. */
    private static int win(CommandContext<CommandSourceStack> context) {
        return fighting(context, boss -> {
            SunAltarEntity altar = altar(context);
            Set<UUID> fighters = new HashSet<>(boss.fighters());
            altar.players().forEach(player -> fighters.add(player.getUUID()));
            altar.won(fighters);
            return "vencido por " + fighters.size();
        });
    }

    private static int rest(CommandContext<CommandSourceStack> context) {
        SunAltarEntity altar = altar(context);
        if (altar == null) return fail(context, "Nenhum altar a até 64 blocos.");
        altar.rest();
        return tell(context, "dormindo");
    }

    private static int state(CommandContext<CommandSourceStack> context) {
        SunAltarEntity altar = altar(context);
        if (altar == null) return fail(context, "Nenhum altar a até 64 blocos.");
        StringBuilder line = new StringBuilder("altar=").append(altar.getBlockPos().toShortString())
            .append(" estado=").append(altar.status().getSerializedName())
            .append(" raio=").append(altar.radius())
            .append(" jogadores=").append(altar.players().size())
            .append(" espera=").append(altar.wait(context.getSource().getLevel())).append('s')
            .append(" com_okami_a_receber=").append(altar.owed())
            .append(" experiencia_a_receber=").append(altar.due());
        SunBoss boss = altar.boss();
        if (boss == null || boss.isRemoved()) line.append(" okami=nenhum");
        else {
            line.append(" okami=").append(boss.mode()).append(" vida=").append(boss.getHealth()).append('/').append(boss.getMaxHealth())
                .append(" fase=").append(boss.phase()).append(" golpe=").append(boss.move()).append(" escudo=").append(boss.shield())
                .append(" segundos=").append(boss.seconds())
                .append(" dificuldade=").append(CompanionConfig.difficulty()).append(" lutaram=").append(boss.fighters().size()).append(" em=").append(boss.blockPosition().toShortString());
        }
        return tell(context, line.toString());
    }

    private static int tell(CommandContext<CommandSourceStack> context, String what) {
        context.getSource().sendSuccess(() -> Component.literal(what), true);
        return 1;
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
                .append(" coleira=").append(pet.collar().getName())
                .append(" mordida=").append(Math.round(pet.getAttributeValue(Attributes.ATTACK_DAMAGE) * 10) / 10.0)
                .append(" golpe=").append(Math.round(pet.blow() * 10) / 10.0)
                .append(" armadura=").append(Math.round(pet.getAttributeValue(Attributes.ARMOR)))
                .append(" cresceu=").append(Math.round(pet.growth() * 100)).append('%')
                .append(" desmaiado=").append(pet.isFainted() ? pet.faintSeconds() + "s" : "nao")
                .append(" alvo=").append(pet.getTarget() == null ? "nenhum" : pet.getTarget().getScoreboardName());
            if (pet instanceof Mount mount) line.append(" selado=").append(mount.isSaddled()).append(" montado=").append(mount.isVehicle());
            if (pet instanceof Guardian guardian) {
                line.append(" recarga_das_espadas=").append(guardian.bladeCooldown())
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
