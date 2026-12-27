package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.npc.shop.ShopCounter;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The player wants to trade: up to this many lots of the line of that side. The server does as many as it can. */
public record ShopTradePayload(int entityId, boolean selling, int line, int lots) implements CustomPacketPayload {
    public static final Type<ShopTradePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "shop_trade"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ShopTradePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, ShopTradePayload::entityId,
        ByteBufCodecs.BOOL, ShopTradePayload::selling,
        ByteBufCodecs.VAR_INT, ShopTradePayload::line,
        ByteBufCodecs.VAR_INT, ShopTradePayload::lots,
        ShopTradePayload::new);

    public static void handleOnServer(ShopTradePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) ShopCounter.trade(player, payload.entityId(), payload.selling(), payload.line(), payload.lots());
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
