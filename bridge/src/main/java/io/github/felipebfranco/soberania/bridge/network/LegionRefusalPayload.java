package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.ClientLegion;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Why the legion did not do what the screen asked. */
public record LegionRefusalPayload(Component why) implements CustomPacketPayload {
    public static final Type<LegionRefusalPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "legion_refusal"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LegionRefusalPayload> STREAM_CODEC = StreamCodec.composite(
        ComponentSerialization.STREAM_CODEC, LegionRefusalPayload::why, LegionRefusalPayload::new);

    public static void handleOnClient(LegionRefusalPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientLegion.refuse(payload.why()));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
