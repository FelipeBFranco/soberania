package io.github.felipebfranco.soberania.bridge.compat;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.network.AdaptationPayload;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.Skills;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * What the bridge knows about the skill Adaptability of Tensura: More Skills, without needing that mod: who has it, and when it adapts
 * to a hit, so that the wheel over the player's head turns. The skill counts in the player's persistent data while the hit comes in: this
 * only reads those numbers, before the hit and at the end of the tick.
 */
public final class AdaptabilityWatch {
    public static final String MOD_ID = "tensuramoreskills";

    private static final ResourceLocation SKILL = ResourceLocation.fromNamespaceAndPath(MOD_ID, "adaptability");
    private static final String ROOT = "tms_adaptability";
    private static final String STACKS = "drStacks";
    private static final String SEVER_IMMUNE = "severImmune";
    /** Lava and fire hit every tick: whatever is learned in this many ticks is shown as one turn. */
    private static final int GAP_TICKS = 8;

    /** Players hit just now, with the numbers from before the hit. Empty when nobody is being hurt. */
    private static final Map<ServerPlayer, Before> HIT = new HashMap<>();

    private record Before(int stacks, boolean immune, int checkAt) {
        static Before read(ServerPlayer player, int checkAt) {
            CompoundTag root = player.getPersistentData().getCompound(ROOT);
            return new Before(root.getInt(STACKS), root.getBoolean(SEVER_IMMUNE), checkAt);
        }
    }

    private AdaptabilityWatch() {}

    /** Only when that mod is there. */
    public static void register() {
        // The skill counts at the lowest priority.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, AdaptabilityWatch::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(AdaptabilityWatch::onServerTick);
        NeoForge.EVENT_BUS.addListener(AdaptabilityWatch::onRegisterCommands);
    }

    /**
     * Null for who does not have it, or is still learning it. Also works on the client: ManasCore sends a player's skills to everyone
     * who sees that player.
     */
    @Nullable
    public static ManasSkillInstance skillOf(Player player) {
        Skills skills = SkillAPI.getSkillsFrom(player);
        ManasSkillInstance skill = skills == null ? null : skills.getSkill(SKILL).orElse(null);
        return skill != null && skill.getMastery() >= 0 ? skill : null;
    }

    public static boolean has(ServerPlayer player) {
        return skillOf(player) != null;
    }

    public static boolean isOn(ServerPlayer player) {
        ManasSkillInstance skill = skillOf(player);
        return skill != null && skill.isToggled();
    }

    public static boolean isMastered(ServerPlayer player) {
        ManasSkillInstance skill = skillOf(player);
        return skill != null && skill.isMastered(player);
    }

    /** Everyone near sees the player's wheel turn one spoke, or make the big turn. */
    public static void turn(ServerPlayer player, boolean strong) {
        AdaptationPayload.sendNear(player, strong);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !HIT.containsKey(player)) {
            HIT.put(player, Before.read(player, 0));
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (HIT.isEmpty()) return;
        int now = event.getServer().getTickCount();
        HIT.entrySet().removeIf(entry -> {
            ServerPlayer player = entry.getKey();
            Before before = entry.getValue();
            if (player.isRemoved() || !player.isAlive()) return true;
            if (now < before.checkAt()) return false;

            Before after = Before.read(player, now + GAP_TICKS);
            boolean strong = becameImmune(before, after);
            if (!strong && !gainedStack(before, after)) return true;
            turn(player, strong);
            entry.setValue(after);
            return false;
        });
    }

    /** With {@link Adaptation} on, the wheel turns for what it learns instead. */
    private static boolean gainedStack(Before before, Before after) {
        return !BridgeConfig.ADAPTATION.get() && after.stacks() > before.stacks();
    }

    private static boolean becameImmune(Before before, Before after) {
        return after.immune() && !before.immune();
    }

    /** For testing: only shows the turn of the wheel, changes nothing in the skill. */
    private static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("soberania").then(Commands.literal("roda").requires(s -> s.hasPermission(2))
            .executes(context -> turnWheel(context, false))
            .then(Commands.literal("forte").executes(context -> turnWheel(context, true)))));
    }

    private static int turnWheel(CommandContext<CommandSourceStack> context, boolean strong) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (!has(player)) {
            context.getSource().sendFailure(Component.literal("Este jogador não tem a Adaptabilidade."));
            return 0;
        }
        turn(player, strong);
        return 1;
    }
}
