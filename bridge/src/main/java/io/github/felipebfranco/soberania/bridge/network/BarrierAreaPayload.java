package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.capital.barrier.BarrierBox;
import io.github.felipebfranco.soberania.bridge.client.BarrierScenes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

/** Where the walls of the capital's barrier are, or that there are none. */
public record BarrierAreaPayload(@Nullable BarrierBox box) implements CustomPacketPayload {
    public static final Type<BarrierAreaPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "barrier_area"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BarrierAreaPayload> STREAM_CODEC = StreamCodec.of(
        (buffer, area) -> {
            buffer.writeBoolean(area.box != null);
            if (area.box == null) return;
            buffer.writeDouble(area.box.minX());
            buffer.writeDouble(area.box.minZ());
            buffer.writeDouble(area.box.maxX());
            buffer.writeDouble(area.box.maxZ());
        },
        buffer -> new BarrierAreaPayload(buffer.readBoolean() ? new BarrierBox(buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble()) : null));

    public static void handleOnClient(BarrierAreaPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> BarrierScenes.setWalls(payload.box));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
