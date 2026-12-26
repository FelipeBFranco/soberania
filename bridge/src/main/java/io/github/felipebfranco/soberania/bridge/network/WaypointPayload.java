package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.ClientWaypoints;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

/** Puts a waypoint on the minimap, or removes it when there is no position. */
public record WaypointPayload(String id, String name, Optional<BlockPos> pos) implements CustomPacketPayload {
    public static final Type<WaypointPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "waypoint"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WaypointPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8, WaypointPayload::id,
        ByteBufCodecs.STRING_UTF8, WaypointPayload::name,
        ByteBufCodecs.optional(BlockPos.STREAM_CODEC), WaypointPayload::pos,
        WaypointPayload::new);

    public static void handleOnClient(WaypointPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientWaypoints.receive(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
