package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.ShopScreen;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/**
 * A stall as this player finds it now. Sent when it opens and after every trade.
 *
 * @param selling the side to show: what the player sells, or what the player buys
 * @param coins   how much changed hands in the trade that {@code note} is about
 * @param spilled whether part of it did not fit in the pockets and lies at the player's feet
 */
public record ShopPayload(int entityId, String speaker, boolean selling, List<Line> sells, List<Line> buys, Till till, Note note, int coins, boolean spilled) implements CustomPacketPayload {
    public static final Type<ShopPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "shop"));

    /**
     * @param full what a lot is worth on a normal day
     * @param now  what it is worth to this player now
     * @param left lots left for today
     * @param same of those, how many before the price falls again
     */
    public record Line(ItemStack stack, String group, int full, int now, int left, int same) {
        static final StreamCodec<RegistryFriendlyByteBuf, Line> STREAM_CODEC = StreamCodec.composite(
            ItemStack.STREAM_CODEC, Line::stack,
            ByteBufCodecs.STRING_UTF8, Line::group,
            ByteBufCodecs.VAR_INT, Line::full,
            ByteBufCodecs.VAR_INT, Line::now,
            ByteBufCodecs.VAR_INT, Line::left,
            ByteBufCodecs.VAR_INT, Line::same,
            Line::new);
    }

    /** The coins the stall pays in a day, those still there, and the ticks until the next day. */
    public record Till(int whole, int left, int renews) {
        static final StreamCodec<RegistryFriendlyByteBuf, Till> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Till::whole,
            ByteBufCodecs.VAR_INT, Till::left,
            ByteBufCodecs.VAR_INT, Till::renews,
            Till::new);
    }

    public enum Note {
        NONE, BOUGHT, SOLD, NO_MONEY, SOLD_OUT, NOTHING_TO_SELL, ENOUGH, PURSE_EMPTY
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, ShopPayload> STREAM_CODEC = StreamCodec.of(ShopPayload::write, ShopPayload::read);
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Line>> LINES = Line.STREAM_CODEC.apply(ByteBufCodecs.list());
    private static final StreamCodec<net.minecraft.network.FriendlyByteBuf, Note> NOTE = NeoForgeStreamCodecs.enumCodec(Note.class);

    private static void write(RegistryFriendlyByteBuf out, ShopPayload shop) {
        out.writeVarInt(shop.entityId);
        out.writeUtf(shop.speaker);
        out.writeBoolean(shop.selling);
        LINES.encode(out, shop.sells);
        LINES.encode(out, shop.buys);
        Till.STREAM_CODEC.encode(out, shop.till);
        NOTE.encode(out, shop.note);
        out.writeVarInt(shop.coins);
        out.writeBoolean(shop.spilled);
    }

    private static ShopPayload read(RegistryFriendlyByteBuf in) {
        return new ShopPayload(in.readVarInt(), in.readUtf(), in.readBoolean(), LINES.decode(in), LINES.decode(in), Till.STREAM_CODEC.decode(in), NOTE.decode(in), in.readVarInt(), in.readBoolean());
    }

    public static void handleOnClient(ShopPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ShopScreen.receive(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
