package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.DharmaWheels;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** A player has just adapted: the wheel over the head turns one spoke, or makes the big turn if {@code strong}. */
public record AdaptationPayload(int playerId, boolean strong) implements CustomPacketPayload {
    public static final Type<AdaptationPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "adaptation"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AdaptationPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, AdaptationPayload::playerId,
        ByteBufCodecs.BOOL, AdaptationPayload::strong,
        AdaptationPayload::new);

    /** Players are tracked from very far; the turn is only worth a packet up close. */
    private static final double RANGE = 48;

    /** Includes the player itself. */
    public static void sendNear(ServerPlayer player, boolean strong) {
        PacketDistributor.sendToPlayersNear(player.serverLevel(), null, player.getX(), player.getY(), player.getZ(), RANGE,
            new AdaptationPayload(player.getId(), strong));
    }

    public static void handleOnClient(AdaptationPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> DharmaWheels.turn(payload.playerId(), payload.strong()));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
