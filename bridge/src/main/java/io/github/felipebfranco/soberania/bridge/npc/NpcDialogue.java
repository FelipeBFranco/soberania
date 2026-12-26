package io.github.felipebfranco.soberania.bridge.npc;

import io.github.felipebfranco.soberania.bridge.compat.GuildCompat;
import io.github.felipebfranco.soberania.bridge.destination.Destinations;
import io.github.felipebfranco.soberania.bridge.mission.MissionTalk;
import io.github.felipebfranco.soberania.bridge.network.DialoguePayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.trading.ItemCost;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Runs conversations on the server. The client only draws the text and says which answer was picked. */
public final class NpcDialogue {
    private static final double MAX_DISTANCE_SQR = 64;
    private static final NpcDefinition.Option BYE =
        new NpcDefinition.Option("Até logo.", java.util.Optional.empty(), java.util.Optional.empty(), java.util.Optional.empty());
    private static final Map<UUID, Talk> TALKS = new HashMap<>();

    private record Talk(int npc, List<NpcDefinition.Option> options) {}

    private NpcDialogue() {}

    public static void open(ServerPlayer player, SoberaniaNpc npc) {
        NpcDefinition definition = npc.definition();
        if (definition == null) {
            player.displayClientMessage(Component.literal("Esta pessoa não tem nada a dizer (" + npc.npcId() + ")."), true);
            return;
        }
        showNode(player, npc, definition, NpcDefinition.START);
    }

    public static void forget(UUID player) {
        TALKS.remove(player);
    }

    private static void showNode(ServerPlayer player, SoberaniaNpc npc, NpcDefinition definition, String id) {
        NpcDefinition.Node node = definition.dialogue().get(id);
        if (node == null) close(player);
        else show(player, npc, node);
    }

    public static void show(ServerPlayer player, SoberaniaNpc npc, NpcDefinition.Node node) {
        List<NpcDefinition.Option> options = node.options().isEmpty() ? List.of(BYE) : node.options();
        TALKS.put(player.getUUID(), new Talk(npc.getId(), options));
        PacketDistributor.sendToPlayer(player, new DialoguePayload(npc.getId(), npc.getName().getString(),
            node.text().replace("{player}", player.getGameProfile().getName()), options.stream().map(NpcDefinition.Option::text).toList()));
    }

    private static void close(ServerPlayer player) {
        forget(player.getUUID());
        PacketDistributor.sendToPlayer(player, DialoguePayload.CLOSE);
    }

    public static void choose(ServerPlayer player, int entityId, int index) {
        Talk talk = TALKS.get(player.getUUID());
        if (talk == null || talk.npc() != entityId || index < 0 || index >= talk.options().size()) return;
        if (!(player.level().getEntity(entityId) instanceof SoberaniaNpc npc) || npc.distanceToSqr(player) > MAX_DISTANCE_SQR) {
            close(player);
            return;
        }
        NpcDefinition definition = npc.definition();
        if (definition == null) {
            close(player);
            return;
        }
        NpcDefinition.Option option = talk.options().get(index);
        if (option.trip().isPresent()) guide(player, npc, option.trip().get());
        else if (option.action().isPresent()) run(player, npc, definition, option.action().get());
        else if (option.next().isPresent()) showNode(player, npc, definition, option.next().get());
        else close(player);
    }

    private static void run(ServerPlayer player, SoberaniaNpc npc, NpcDefinition definition, NpcDefinition.Action action) {
        switch (action) {
            case SHOP -> {
                close(player);
                if (!npc.openShop(player)) say(player, npc, "Estou atendendo outra pessoa. Já falo com você.");
            }
            case MISSION -> definition.missions().ifPresent(chain -> MissionTalk.show(player, npc, chain));
            case ACCEPT_MISSION -> definition.missions().ifPresent(chain -> MissionTalk.accept(player, npc, chain));
            case DELIVER_MISSION -> definition.missions().ifPresent(chain -> MissionTalk.deliver(player, npc, chain));
            case CONTRACTS -> {
                close(player);
                if (!GuildCompat.openBoard(player, npc)) say(player, npc, "O quadro de contratos está fechado hoje.");
            }
            case JOIN_GUILD -> {
                close(player);
                if (!GuildCompat.register(player, npc)) say(player, npc, "Não encontro o livro de registros. Volte depois.");
            }
        }
    }

    private static void guide(ServerPlayer player, SoberaniaNpc npc, NpcDefinition.Trip trip) {
        ItemCost cost = trip.cost();
        if (!player.isCreative() && count(player, cost) < cost.count()) {
            say(player, npc, "Mapa bom custa caro: " + cost.count() + "x " + cost.itemStack().getHoverName().getString() + ". Volte quando tiver.");
            return;
        }
        say(player, npc, "Um instante, deixe eu achar o pergaminho certo...");
        Destinations.find(player, trip.structure(), found -> {
            if (found.isEmpty()) {
                say(player, npc, "Não conheço nenhum lugar assim por perto. Guarde suas moedas.");
                return;
            }
            if (!player.isCreative()) {
                // The search takes a while; the coins may have been spent meanwhile.
                if (count(player, cost) < cost.count()) {
                    say(player, npc, "E as moedas, para onde foram? Volte quando tiver.");
                    return;
                }
                take(player, cost);
            }
            Destinations.guide(player, trip.structure(), trip.name(), found.get(), true);
            say(player, npc, "Aqui está: " + trip.name() + ", a uns " + Destinations.distance(player, found.get())
                + " blocos daqui. Marquei no mapa e no seu minimapa.");
        });
    }

    public static void say(ServerPlayer player, SoberaniaNpc npc, String text) {
        show(player, npc, new NpcDefinition.Node(text, List.of()));
    }

    public static int count(ServerPlayer player, ItemCost cost) {
        return player.getInventory().items.stream().filter(cost::test).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum();
    }

    /** Takes the full cost. Call only after {@link #count} said there is enough. */
    public static void take(ServerPlayer player, ItemCost cost) {
        int left = cost.count();
        for (net.minecraft.world.item.ItemStack stack : player.getInventory().items) {
            if (left <= 0) break;
            if (!cost.test(stack)) continue;
            int used = Math.min(left, stack.getCount());
            stack.shrink(used);
            left -= used;
        }
    }
}
