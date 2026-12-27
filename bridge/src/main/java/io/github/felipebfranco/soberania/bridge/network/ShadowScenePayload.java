package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.ShadowScenes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

/** A shadow comes out of its owner's shadow, or goes back into it. Everyone near sees it. */
public record ShadowScenePayload(int body, int owner, Vec3 spot, float width, float height, boolean rising) implements CustomPacketPayload {
    public static final Type<ShadowScenePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "shadow_scene"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ShadowScenePayload> STREAM_CODEC = StreamCodec.of(
        (buffer, scene) -> {
            buffer.writeVarInt(scene.body);
            buffer.writeInt(scene.owner);
            buffer.writeVec3(scene.spot);
            buffer.writeFloat(scene.width);
            buffer.writeFloat(scene.height);
            buffer.writeBoolean(scene.rising);
        },
        buffer -> new ShadowScenePayload(buffer.readVarInt(), buffer.readInt(), buffer.readVec3(), buffer.readFloat(), buffer.readFloat(), buffer.readBoolean()));

    private static final double RANGE = 48;

    public static void send(ServerLevel level, Entity body, @Nullable Entity owner, boolean rising) {
        PacketDistributor.sendToPlayersNear(level, null, body.getX(), body.getY(), body.getZ(), RANGE,
            new ShadowScenePayload(body.getId(), owner == null ? -1 : owner.getId(), body.position(), body.getBbWidth(), body.getBbHeight(), rising));
    }

    public static void handleOnClient(ShadowScenePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ShadowScenes.play(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
