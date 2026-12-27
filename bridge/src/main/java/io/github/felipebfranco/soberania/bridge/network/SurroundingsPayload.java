package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.adaptability.Surroundings;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** What the receiving player is adapted to. A player's own computer is the one that moves it, so it has to know. Sent only on change. */
public record SurroundingsPayload(int places) implements CustomPacketPayload {
    public static final Type<SurroundingsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "surroundings"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SurroundingsPayload> STREAM_CODEC =
        StreamCodec.composite(ByteBufCodecs.VAR_INT, SurroundingsPayload::places, SurroundingsPayload::new);

    public static void handleOnClient(SurroundingsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> Surroundings.onClientTold(payload.places()));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
