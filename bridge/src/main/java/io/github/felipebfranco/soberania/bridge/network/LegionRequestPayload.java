package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.shadow.Legions;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

/** Something the player did on the legion's screen. The server decides whether it can be. */
public record LegionRequestPayload(int action, int slot, Optional<ResourceLocation> creature) implements CustomPacketPayload {
    public static final Type<LegionRequestPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "legion_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LegionRequestPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, LegionRequestPayload::action,
        ByteBufCodecs.VAR_INT, LegionRequestPayload::slot,
        ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), LegionRequestPayload::creature,
        LegionRequestPayload::new);

    public static void send(int action, int slot, Optional<ResourceLocation> creature) {
        PacketDistributor.sendToServer(new LegionRequestPayload(action, slot, creature));
    }

    public static void handleOnServer(LegionRequestPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) Legions.request(player, payload.action(), payload.slot(), payload.creature().orElse(null));
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
