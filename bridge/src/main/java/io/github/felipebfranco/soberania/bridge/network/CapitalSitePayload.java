package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.SignScenes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

/** The corner the capital was built from, for its signs, or that there is no city with signs here. */
public record CapitalSitePayload(@Nullable BlockPos origin) implements CustomPacketPayload {
    public static final Type<CapitalSitePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "capital_site"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CapitalSitePayload> STREAM_CODEC = StreamCodec.of(
        (buffer, site) -> buffer.writeNullable(site.origin, (to, origin) -> to.writeBlockPos(origin)),
        buffer -> new CapitalSitePayload(buffer.readNullable(from -> from.readBlockPos())));

    public static void handleOnClient(CapitalSitePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> SignScenes.setSite(payload.origin));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
