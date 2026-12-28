package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.tiers.ArmorPowers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The player asked for the crystal step. Where it leads is for the server to say. */
public record CrystalStepPayload() implements CustomPacketPayload {
    public static final Type<CrystalStepPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "crystal_step"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CrystalStepPayload> STREAM_CODEC = StreamCodec.unit(new CrystalStepPayload());

    public static void handleOnServer(CrystalStepPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) ArmorPowers.step(player);
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
