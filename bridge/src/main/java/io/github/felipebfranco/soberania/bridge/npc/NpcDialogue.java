package io.github.felipebfranco.soberania.bridge.npc;

import io.github.felipebfranco.soberania.bridge.compat.GuildCompat;
import io.github.felipebfranco.soberania.bridge.destination.Destinations;
import io.github.felipebfranco.soberania.bridge.mission.MissionTalk;
import io.github.felipebfranco.soberania.bridge.nations.EnvoyTalk;
import io.github.felipebfranco.soberania.bridge.nations.Governments;
import io.github.felipebfranco.soberania.bridge.nations.WorldView;
import io.github.felipebfranco.soberania.bridge.network.DialoguePayload;
import io.github.felipebfranco.soberania.bridge.npc.shop.ShopCounter;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.trading.ItemCost;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/** Runs conversations on the server. The client only draws the text and says which answer was picked. */
public final class NpcDialogue {
    private static final double MAX_DISTANCE_SQR = 64;
    private static final Choice BYE = Choice.close("Até logo.");
    private static final Map<UUID, Talk> TALKS = new HashMap<>();

    /** An answer the player may pick, and what it does. */
    public record Choice(String text, BiConsumer<ServerPlayer, SoberaniaNpc> action) {
        public static Choice close(String text) {
            return new Choice(text, (player, npc) -> NpcDialogue.close(player));
        }
    }

    private record Talk(int npc, List<Choice> choices) {}

    private NpcDialogue() {}

    /**
     * Clicking on someone is talking to them, whatever is in the hand. The grave key takes over the common click on any creature, and it is
     * what whoever has just died is holding: this comes one step before it.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClick(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!(event.getTarget() instanceof SoberaniaNpc npc) || event.getHand() != InteractionHand.MAIN_HAND) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (event.getEntity() instanceof ServerPlayer player) open(player, npc);
    }

    public static void open(ServerPlayer player, SoberaniaNpc npc) {
        if (npc.isEnvoy()) {
            EnvoyTalk.open(player, npc);
            return;
        }
        NpcDefinition definition = npc.definition();
        if (definition == null) {
            player.displayClientMessage(Component.literal("Esta pessoa não tem nada a dizer (" + npc.npcId() + ")."), true);
            return;
        }
        NpcDefinition.Node start = definition.dialogue().get(NpcDefinition.START);
        if (start != null && npc.hasSayings()) show(player, npc, new NpcDefinition.Node(Sayings.tell(player, definition.sayings()), start.options()));
        else showNode(player, npc, definition, NpcDefinition.START);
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
        showChoices(player, npc, node.text(), node.options().stream()
            .map(option -> new Choice(option.text(), (p, n) -> pick(p, n, option))).toList());
    }

    /** With no choices, the only answer is goodbye. */
    public static void showChoices(ServerPlayer player, SoberaniaNpc npc, String text, List<Choice> choices) {
        List<Choice> shown = choices.isEmpty() ? List.of(BYE) : choices;
        TALKS.put(player.getUUID(), new Talk(npc.getId(), shown));
        PacketDistributor.sendToPlayer(player, new DialoguePayload(npc.getId(), NpcTexts.name(npc.getName()),
            text.replace("{player}", player.getGameProfile().getName()), shown.stream().map(Choice::text).toList()));
    }

    public static void close(ServerPlayer player) {
        forget(player.getUUID());
        PacketDistributor.sendToPlayer(player, DialoguePayload.CLOSE);
    }

    public static void choose(ServerPlayer player, int entityId, int index) {
        Talk talk = TALKS.get(player.getUUID());
        if (talk == null || talk.npc() != entityId || index < 0 || index >= talk.choices().size()) return;
        if (!(player.level().getEntity(entityId) instanceof SoberaniaNpc npc) || npc.distanceToSqr(player) > MAX_DISTANCE_SQR) {
            close(player);
            return;
        }
        talk.choices().get(index).action().accept(player, npc);
    }

    private static void pick(ServerPlayer player, SoberaniaNpc npc, NpcDefinition.Option option) {
        NpcDefinition definition = npc.definition();
        if (definition == null) {
            close(player);
            return;
        }
        if (option.trip().isPresent()) guide(player, npc, option.trip().get());
        else if (option.action().isPresent()) run(player, npc, definition, option.action().get());
        else if (option.next().isPresent()) showNode(player, npc, definition, option.next().get());
        else close(player);
    }

    private static void run(ServerPlayer player, SoberaniaNpc npc, NpcDefinition definition, NpcDefinition.Action action) {
        switch (action) {
            case SHOP -> {
                close(player);
                if (!ShopCounter.open(player, npc, false) && !npc.openShop(player)) say(player, npc, "Hoje não tenho nada para vender.");
            }
            case SELL -> {
                close(player);
                if (!ShopCounter.open(player, npc, true)) say(player, npc, "Hoje não estou comprando nada.");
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
            case GOVERNMENT -> Governments.talk(player, npc);
            case EXCHANGE -> EnvoyTalk.exchange(player, npc);
            case WORLD -> {
                close(player);
                WorldView.show(player);
            }
        }
    }

    private static void guide(ServerPlayer player, SoberaniaNpc npc, NpcDefinition.Trip trip) {
        ItemCost cost = trip.cost();
        if (!player.isCreative() && count(player, cost) < cost.count()) {
            say(player, npc, "Mapa bom custa caro: " + cost.count() + "x " + ItemNames.mark(cost.itemStack().getItem()) + ". Volte quando tiver.");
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
