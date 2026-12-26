package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.compat.GuildCompat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The guild contracts of the server's datapacks: Tensura Guild itself never sends them, and hides the ones the client lacks. */
public record GuildTasksPayload(CompoundTag tasks) implements CustomPacketPayload {
    public static final Type<GuildTasksPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "guild_tasks"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GuildTasksPayload> STREAM_CODEC =
        ByteBufCodecs.TRUSTED_COMPOUND_TAG.<RegistryFriendlyByteBuf>cast().map(GuildTasksPayload::new, GuildTasksPayload::tasks);

    public static void handleOnClient(GuildTasksPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> GuildCompat.receive(payload.tasks()));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
