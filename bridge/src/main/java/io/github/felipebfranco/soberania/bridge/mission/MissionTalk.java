package io.github.felipebfranco.soberania.bridge.mission;

import io.github.felipebfranco.soberania.bridge.npc.NpcDefinition.Action;
import io.github.felipebfranco.soberania.bridge.npc.NpcDefinition.Node;
import io.github.felipebfranco.soberania.bridge.npc.NpcDefinition.Option;
import io.github.felipebfranco.soberania.bridge.npc.NpcDefinition;
import io.github.felipebfranco.soberania.bridge.npc.NpcDialogue;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** What a mission giver says, depending on where the player is in the chain. */
public final class MissionTalk {
    private MissionTalk() {}

    public static void show(ServerPlayer player, SoberaniaNpc npc, ResourceLocation id) {
        Mission.Chain chain = Missions.chain(id);
        if (chain == null) return;
        MissionProgress.State state = MissionProgress.of(player.server).state(player.getUUID(), id);
        Mission mission = Missions.current(chain, state);
        if (mission == null) {
            NpcDialogue.say(player, npc, chain.finished());
        } else if (!state.active) {
            NpcDialogue.show(player, npc, new Node("§4" + mission.title() + "§r\n" + mission.offer() + "\n\n" + objectives(player, mission, state),
                List.of(Option.run("Eu aceito.", Action.ACCEPT_MISSION), Option.goTo("Agora não.", NpcDefinition.START))));
        } else if (Missions.complete(player, mission, state)) {
            NpcDialogue.show(player, npc, new Node("§4" + mission.title() + "§r\n" + objectives(player, mission, state),
                List.of(Option.run("Está feito.", Action.DELIVER_MISSION))));
        } else {
            NpcDialogue.show(player, npc, new Node("§4" + mission.title() + "§r\n" + mission.waiting() + "\n\n" + objectives(player, mission, state),
                List.of(Option.goTo("Volto já.", "bye"))));
        }
    }

    public static void accept(ServerPlayer player, SoberaniaNpc npc, ResourceLocation id) {
        Mission.Chain chain = Missions.chain(id);
        if (chain == null) return;
        MissionProgress.State state = MissionProgress.of(player.server).state(player.getUUID(), id);
        Mission mission = Missions.current(chain, state);
        if (mission != null && !state.active) Missions.start(player, mission, state);
        show(player, npc, id);
    }

    public static void deliver(ServerPlayer player, SoberaniaNpc npc, ResourceLocation id) {
        Mission.Chain chain = Missions.chain(id);
        if (chain == null) return;
        MissionProgress.State state = MissionProgress.of(player.server).state(player.getUUID(), id);
        Mission mission = Missions.current(chain, state);
        // Items may have been dropped since the window opened.
        if (mission == null || !state.active || !Missions.complete(player, mission, state)) {
            show(player, npc, id);
            return;
        }
        Missions.finish(player, mission, state);
        NpcDialogue.show(player, npc, new Node(mission.done(),
            List.of(Option.run("E agora?", Action.MISSION), Option.goTo("Até logo.", "bye"))));
    }

    private static String objectives(ServerPlayer player, Mission mission, MissionProgress.State state) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < mission.objectives().size(); i++) {
            Mission.Objective objective = mission.objectives().get(i);
            int done = Missions.done(player, objective, state, i);
            if (i > 0) text.append('\n');
            text.append(done >= objective.amount() ? "§2✔ " : "§8• ").append(objective.text());
            if (objective.amount() > 1) text.append(" (").append(done).append('/').append(objective.amount()).append(')');
            text.append("§r");
        }
        return text.toString();
    }
}
