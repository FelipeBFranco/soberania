package io.github.felipebfranco.soberania.bridge.mission;

import io.github.felipebfranco.soberania.bridge.compat.GuildMissions;
import io.github.felipebfranco.soberania.bridge.mission.Mission.Objective;
import io.github.felipebfranco.soberania.bridge.nations.Contracts;
import io.github.felipebfranco.soberania.bridge.network.MissionBoardPayload;
import io.github.felipebfranco.soberania.bridge.network.MissionBoardPayload.Entry;
import io.github.felipebfranco.soberania.bridge.network.MissionBoardPayload.Line;
import io.github.felipebfranco.soberania.bridge.npc.NpcDefinition;
import io.github.felipebfranco.soberania.bridge.npc.NpcDefinitions;
import io.github.felipebfranco.soberania.bridge.npc.NpcDialogue;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What each player's screen shows of the missions they carry, whoever gave them. Looks once a second, because what is in the bags changes
 * without telling anybody, and sends only what changed. Nothing is kept: a mission taken long ago shows like a new one.
 */
public final class MissionBoard {
    private static final Map<UUID, List<Entry>> TOLD = new HashMap<>();

    private MissionBoard() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && (player.tickCount + player.getId()) % 20 == 0) refresh(player);
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        TOLD.remove(event.getEntity().getUUID());
    }

    static void refresh(ServerPlayer player) {
        List<Entry> now = new ArrayList<>();
        ours(player, now);
        Contracts.Running job = Contracts.running(player);
        if (job != null) {
            now.add(new Entry("reino", Component.translatable("soberania_bridge.missao.contrato", job.nation()),
                Component.translatable("soberania_bridge.missao.receber", job.nation()), List.of(new Line(Component.translatable("soberania_bridge.missao.derrotar", job.target()), job.done(), job.amount()))));
        }
        GuildMissions.collect(player, now);
        List<Entry> before = now.isEmpty() ? TOLD.remove(player.getUUID()) : TOLD.put(player.getUUID(), now);
        if (!now.equals(before == null ? List.of() : before)) PacketDistributor.sendToPlayer(player, new MissionBoardPayload(now));
    }

    private static void ours(ServerPlayer player, List<Entry> into) {
        Map<ResourceLocation, MissionProgress.State> states = MissionProgress.of(player.server).states(player.getUUID());
        for (Map.Entry<ResourceLocation, MissionProgress.State> one : states.entrySet()) {
            MissionProgress.State state = one.getValue();
            Mission.Chain chain = state.active ? Missions.chain(one.getKey()) : null;
            Mission mission = chain == null ? null : Missions.current(chain, state);
            if (mission == null) continue;
            List<Line> lines = new ArrayList<>();
            for (int i = 0; i < mission.objectives().size(); i++) lines.add(line(player, mission.objectives().get(i), state, i));
            into.add(new Entry(one.getKey() + "/" + state.index, Component.literal(mission.title()), giver(one.getKey()), lines));
        }
    }

    /** What has to be handed over counts one by one here: how much is missing is what the player wants to know. */
    private static Line line(ServerPlayer player, Objective objective, MissionProgress.State state, int index) {
        if (objective.deliver().isPresent()) {
            int amount = objective.deliver().get().count();
            return new Line(Component.literal(objective.text()), Math.min(NpcDialogue.count(player, objective.deliver().get()), amount), amount);
        }
        return new Line(Component.literal(objective.text()), Missions.done(player, objective, state, index), objective.amount());
    }

    private static Component giver(ResourceLocation chain) {
        for (NpcDefinition npc : NpcDefinitions.all().values()) {
            if (npc.missions().filter(chain::equals).isPresent()) return Component.translatable("soberania_bridge.missao.falar", npc.name());
        }
        return Component.translatable("soberania_bridge.missao.capital");
    }
}
