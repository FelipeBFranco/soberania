package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.PassageScenes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Where somebody's passage to the capital is at.
 *
 * @param who the player
 * @param age for how long this stage has been going on, in ticks: whoever comes near later sees it from there
 * @param lasts how long the circle takes from opening to the passage
 * @param spot where the player will be put back together; only means something in {@link Stage#ARRIVES}
 */
public record PassagePayload(int who, Stage stage, int age, int lasts, Vec3 spot) implements CustomPacketPayload {
    public enum Stage {OPENS, DISSOLVES, ARRIVES, BREAKS}

    public static final Type<PassagePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "passage"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PassagePayload> STREAM_CODEC = StreamCodec.of(
        (buffer, passage) -> {
            buffer.writeVarInt(passage.who);
            buffer.writeEnum(passage.stage);
            buffer.writeVarInt(passage.age);
            buffer.writeVarInt(passage.lasts);
            buffer.writeVec3(passage.spot);
        },
        buffer -> new PassagePayload(buffer.readVarInt(), buffer.readEnum(Stage.class), buffer.readVarInt(), buffer.readVarInt(), buffer.readVec3()));

    public static void handleOnClient(PassagePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> PassageScenes.play(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
