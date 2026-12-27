package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.capital.barrier.BarrierBox;
import io.github.felipebfranco.soberania.bridge.client.BarrierScenes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Somebody met the capital's barrier: the creature that comes apart from now on, or a shot that goes out.
 *
 * @param creature false for a shot, which is gone already
 * @param contact where on the wall, or the feet of one that was born inside
 */
public record BarrierTouchPayload(int body, boolean creature, Vec3 spot, float width, float height, Vec3 contact, BarrierBox.Side side) implements CustomPacketPayload {
    /** From the touch until the server takes the creature away, in ticks. */
    public static final int LASTS = 40;

    public static final Type<BarrierTouchPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "barrier_touch"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BarrierTouchPayload> STREAM_CODEC = StreamCodec.of(
        (buffer, touch) -> {
            buffer.writeVarInt(touch.body);
            buffer.writeBoolean(touch.creature);
            buffer.writeVec3(touch.spot);
            buffer.writeFloat(touch.width);
            buffer.writeFloat(touch.height);
            buffer.writeVec3(touch.contact);
            buffer.writeEnum(touch.side);
        },
        buffer -> new BarrierTouchPayload(buffer.readVarInt(), buffer.readBoolean(), buffer.readVec3(), buffer.readFloat(), buffer.readFloat(),
            buffer.readVec3(), buffer.readEnum(BarrierBox.Side.class)));

    public static BarrierTouchPayload of(Entity body, BarrierBox.Contact contact) {
        return new BarrierTouchPayload(body.getId(), body instanceof LivingEntity, body.position(), body.getBbWidth(), body.getBbHeight(),
            new Vec3(contact.x(), contact.y(), contact.z()), contact.side());
    }

    public static void handleOnClient(BarrierTouchPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> BarrierScenes.play(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
