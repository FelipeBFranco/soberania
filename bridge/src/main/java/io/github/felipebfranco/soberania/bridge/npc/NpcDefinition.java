package io.github.felipebfranco.soberania.bridge.npc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * An NPC described by {@code data/<ns>/npcs/<id>.json}: looks, dialogue and shop. With {@code player}, it wears that player's skin, whatever
 * it is today. With {@code "pose": "trono"} it sits as the emperor does, in armour, on a seat it brings along.
 * {@code slim} says the skin has the narrow arms. What it trades is in the {@link io.github.felipebfranco.soberania.bridge.npc.shop.Shop} of the same id.
 * With {@code sayings}, each talk opens with one of them instead of the text of {@code start}, and it may say one aloud: see {@link Sayings}.
 */
public record NpcDefinition(String name, String skin, boolean slim, Optional<String> player, Optional<ItemStack> hand, Posture pose, List<String> sayings,
                            Map<String, Node> dialogue, List<Trade> trades, Optional<ResourceLocation> missions) {
    public static final String START = "start";

    public static final Codec<NpcDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.fieldOf("name").forGetter(NpcDefinition::name),
        Codec.STRING.fieldOf("skin").forGetter(NpcDefinition::skin),
        Codec.BOOL.optionalFieldOf("slim", false).forGetter(NpcDefinition::slim),
        Codec.STRING.optionalFieldOf("player").forGetter(NpcDefinition::player),
        ItemStack.CODEC.optionalFieldOf("hand").forGetter(NpcDefinition::hand),
        Posture.CODEC.optionalFieldOf("pose", Posture.STANDING).forGetter(NpcDefinition::pose),
        Codec.STRING.listOf().optionalFieldOf("sayings", List.of()).forGetter(NpcDefinition::sayings),
        Codec.unboundedMap(Codec.STRING, Node.CODEC).fieldOf("dialogue").forGetter(NpcDefinition::dialogue),
        Trade.CODEC.listOf().optionalFieldOf("trades", List.of()).forGetter(NpcDefinition::trades),
        ResourceLocation.CODEC.optionalFieldOf("missions").forGetter(NpcDefinition::missions)
    ).apply(i, NpcDefinition::new));

    public MerchantOffers offers() {
        MerchantOffers offers = new MerchantOffers();
        for (Trade trade : trades) offers.add(trade.toOffer());
        return offers;
    }

    public enum Posture implements net.minecraft.util.StringRepresentable {
        STANDING("em_pe"), ENTHRONED("trono");

        static final Codec<Posture> CODEC = net.minecraft.util.StringRepresentable.fromEnum(Posture::values);
        private final String id;

        Posture(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    /** One line of dialogue and what the player may answer. */
    public record Node(String text, List<Option> options) {
        static final Codec<Node> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("text").forGetter(Node::text),
            Option.CODEC.listOf().optionalFieldOf("options", List.of()).forGetter(Node::options)
        ).apply(i, Node::new));
    }

    /** An answer: goes to another node, runs an action, or closes the window when it does neither. */
    public record Option(String text, Optional<String> next, Optional<Action> action, Optional<Trip> trip) {
        static final Codec<Option> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("text").forGetter(Option::text),
            Codec.STRING.optionalFieldOf("next").forGetter(Option::next),
            Action.CODEC.optionalFieldOf("action").forGetter(Option::action),
            Trip.CODEC.optionalFieldOf("trip").forGetter(Option::trip)
        ).apply(i, Option::new));

        public static Option goTo(String text, String node) {
            return new Option(text, Optional.of(node), Optional.empty(), Optional.empty());
        }

        public static Option run(String text, Action action) {
            return new Option(text, Optional.empty(), Optional.of(action), Optional.empty());
        }
    }

    /** A place the NPC can point to: map and waypoint, for a price. */
    public record Trip(String structure, String name, ItemCost cost) {
        static final Codec<Trip> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("structure").forGetter(Trip::structure),
            Codec.STRING.fieldOf("name").forGetter(Trip::name),
            ItemCost.CODEC.fieldOf("cost").forGetter(Trip::cost)
        ).apply(i, Trip::new));
    }

    public record Trade(ItemCost cost, Optional<ItemCost> extraCost, ItemStack result, int stock) {
        static final Codec<Trade> CODEC = RecordCodecBuilder.create(i -> i.group(
            ItemCost.CODEC.fieldOf("cost").forGetter(Trade::cost),
            ItemCost.CODEC.optionalFieldOf("extra_cost").forGetter(Trade::extraCost),
            ItemStack.CODEC.fieldOf("result").forGetter(Trade::result),
            Codec.intRange(1, 999).optionalFieldOf("stock", 64).forGetter(Trade::stock)
        ).apply(i, Trade::new));

        MerchantOffer toOffer() {
            return new MerchantOffer(cost, extraCost, result.copy(), stock, 0, 0);
        }
    }

    public enum Action implements net.minecraft.util.StringRepresentable {
        SHOP, SELL, MISSION, ACCEPT_MISSION, DELIVER_MISSION, CONTRACTS, JOIN_GUILD, EXCHANGE, WORLD, GOVERNMENT;

        static final Codec<Action> CODEC = net.minecraft.util.StringRepresentable.fromEnum(Action::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
