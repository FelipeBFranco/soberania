package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.armor3d.ClientMetalPowers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * How the gauge of a player's armor stands. The player hears of every step of it; the others, only when the special state opens or ends.
 *
 * @param metal  the set that is on, in the order of the metals, or -1
 * @param charge from 0 to 100
 * @param surge  ticks left of the special state
 */
public record MetalPowerPayload(int playerId, int metal, int charge, int surge) implements CustomPacketPayload {
    public static final Type<MetalPowerPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "metal_power"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MetalPowerPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, MetalPowerPayload::playerId,
        ByteBufCodecs.VAR_INT, MetalPowerPayload::metal,
        ByteBufCodecs.VAR_INT, MetalPowerPayload::charge,
        ByteBufCodecs.VAR_INT, MetalPowerPayload::surge,
        MetalPowerPayload::new);

    public static void handleOnClient(MetalPowerPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientMetalPowers.receive(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
