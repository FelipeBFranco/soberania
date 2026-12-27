package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.shadow.Ghosts;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashSet;
import java.util.Set;

/** All the shadows out, near or far, that this player walks through. */
public record GhostsPayload(Set<Integer> shadows) implements CustomPacketPayload {
    public static final Type<GhostsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "ghosts"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GhostsPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.collection(HashSet::new, ByteBufCodecs.VAR_INT), payload -> new HashSet<>(payload.shadows()), GhostsPayload::new);

    public static void handleOnClient(GhostsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> Ghosts.receive(payload.shadows()));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
