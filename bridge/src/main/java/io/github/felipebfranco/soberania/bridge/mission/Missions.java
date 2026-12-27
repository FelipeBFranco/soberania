package io.github.felipebfranco.soberania.bridge.mission;

import io.github.felipebfranco.soberania.bridge.destination.Destinations;
import io.github.felipebfranco.soberania.bridge.mission.Mission.Objective;
import io.github.felipebfranco.soberania.bridge.npc.NpcDialogue;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** The rules of the missions: what counts, when one is complete and what it pays. */
public final class Missions {
    private static final int VISIT_RADIUS = 48;
    private static final double SHARED_KILL_RADIUS_SQR = 32 * 32;
    private static Map<ResourceLocation, Mission.Chain> chains = Map.of();

    private Missions() {}

    public static void replace(Map<ResourceLocation, Mission.Chain> loaded) {
        chains = loaded;
    }

    public static @Nullable Mission.Chain chain(ResourceLocation id) {
        return chains.get(id);
    }

    static @Nullable Mission current(Mission.Chain chain, MissionProgress.State state) {
        return state.index < chain.missions().size() ? chain.missions().get(state.index) : null;
    }

    /** How much of an objective is done, up to its amount. */
    static int done(ServerPlayer player, Objective objective, MissionProgress.State state, int index) {
        int done;
        if (objective.deliver().isPresent()) {
            done = NpcDialogue.count(player, objective.deliver().get()) >= objective.deliver().get().count() ? objective.amount() : 0;
        } else if (objective.advancement().isPresent()) {
            AdvancementHolder advancement = player.server.getAdvancements().get(objective.advancement().get());
            done = advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone() ? objective.amount() : 0;
        } else {
            done = state.count(index);
        }
        return Math.min(done, objective.amount());
    }

    static boolean complete(ServerPlayer player, Mission mission, MissionProgress.State state) {
        for (int i = 0; i < mission.objectives().size(); i++) {
            if (done(player, mission.objectives().get(i), state, i) < mission.objectives().get(i).amount()) return false;
        }
        return true;
    }

    static void start(ServerPlayer player, Mission mission, MissionProgress.State state) {
        state.active = true;
        state.counts = new int[mission.objectives().size()];
        state.target = null;
        MissionProgress.of(player.server).setDirty();
        MissionBoard.refresh(player);
        for (int i = 0; i < mission.objectives().size(); i++) {
            Objective objective = mission.objectives().get(i);
            if (objective.visit().isEmpty()) continue;
            int index = i;
            Destinations.find(player, objective.visit().get(), found -> {
                if (!state.active) return;
                if (found.isEmpty()) {
                    // No such place in reach of this world: do not leave the player stuck.
                    state.add(index, objective.amount());
                    player.sendSystemMessage(Component.literal("Os batedores não acharam o lugar. Esta parte está dispensada.").withStyle(ChatFormatting.YELLOW));
                } else {
                    state.target = found.get();
                    Destinations.guide(player, "mission", mission.title(), found.get(), true);
                }
                MissionProgress.of(player.server).setDirty();
            });
        }
    }

    static void finish(ServerPlayer player, Mission mission, MissionProgress.State state) {
        for (Objective objective : mission.objectives()) objective.deliver().ifPresent(cost -> NpcDialogue.take(player, cost));
        state.index++;
        state.active = false;
        state.counts = new int[0];
        state.target = null;
        MissionProgress.of(player.server).setDirty();
        MissionBoard.refresh(player);
        Destinations.clear(player, "mission");
        for (ItemStack reward : mission.rewards()) ItemHandlerHelper.giveItemToPlayer(player, reward.copy());
        mission.advancement().ifPresent(id -> award(player, id));
    }

    public static void award(ServerPlayer player, ResourceLocation id) {
        AdvancementHolder advancement = player.server.getAdvancements().get(id);
        if (advancement == null) return;
        for (String criterion : player.getAdvancements().getOrStartProgress(advancement).getRemainingCriteria()) {
            player.getAdvancements().award(advancement, criterion);
        }
    }

    /** A kill counts for everyone close by, so friends playing together advance together. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !(killer(event) instanceof ServerPlayer killer)) return;
        for (ServerPlayer player : killer.serverLevel().players()) {
            if (player == killer || player.distanceToSqr(killer) <= SHARED_KILL_RADIUS_SQR) countKill(player, victim);
        }
    }

    private static @Nullable LivingEntity killer(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player) return player;
        return event.getSource().getEntity() instanceof OwnableEntity pet ? pet.getOwner() : null;
    }

    private static void countKill(ServerPlayer player, LivingEntity victim) {
        forEachActive(player, (mission, state) -> {
            for (int i = 0; i < mission.objectives().size(); i++) {
                Objective objective = mission.objectives().get(i);
                if (objective.kill().isEmpty() || state.count(i) >= objective.amount() || !matches(victim, objective.kill().get())) continue;
                advance(player, mission, state, i);
            }
        });
    }

    private static boolean matches(LivingEntity victim, String target) {
        return target.startsWith("#")
            ? victim.getType().is(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(target.substring(1))))
            : BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString().equals(target);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameTime() % 20 != 0) return;
        forEachActive(player, (mission, state) -> {
            BlockPos target = state.target;
            if (target == null || player.level().dimension() != net.minecraft.world.level.Level.OVERWORLD) return;
            double dx = player.getX() - target.getX(), dz = player.getZ() - target.getZ();
            if (dx * dx + dz * dz > VISIT_RADIUS * VISIT_RADIUS) return;
            state.target = null;
            Destinations.clear(player, "mission");
            for (int i = 0; i < mission.objectives().size(); i++) {
                if (mission.objectives().get(i).visit().isPresent() && state.count(i) == 0) advance(player, mission, state, i);
            }
        });
    }

    private static void advance(ServerPlayer player, Mission mission, MissionProgress.State state, int index) {
        Objective objective = mission.objectives().get(index);
        state.add(index, 1);
        MissionProgress.of(player.server).setDirty();
        MissionBoard.refresh(player);
        player.displayClientMessage(Component.literal(objective.text() + ": " + state.count(index) + "/" + objective.amount()).withStyle(ChatFormatting.GOLD), true);
        if (complete(player, mission, state)) {
            player.sendSystemMessage(Component.literal("Missão \"" + mission.title() + "\" cumprida. Volte à capital.").withStyle(ChatFormatting.GOLD));
        }
    }

    private static void forEachActive(ServerPlayer player, java.util.function.BiConsumer<Mission, MissionProgress.State> action) {
        MissionProgress.of(player.server).states(player.getUUID()).forEach((id, state) -> {
            Mission.Chain chain = chains.get(id);
            Mission mission = chain == null || !state.active ? null : current(chain, state);
            if (mission != null) action.accept(mission, state);
        });
    }

    /** Shows the waypoint of a running mission again after logging in. */
    public static void restoreWaypoints(ServerPlayer player) {
        forEachActive(player, (mission, state) -> {
            if (state.target != null) Destinations.guide(player, "mission", mission.title(), state.target, false);
        });
    }
}
