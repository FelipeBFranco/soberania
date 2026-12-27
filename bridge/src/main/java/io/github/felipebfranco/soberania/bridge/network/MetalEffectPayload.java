package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.armor3d.ArmorEffects;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Vector3f;

/**
 * Something a power of the armor did that has to be seen. The damage was already dealt.
 *
 * @param what  one of the kinds below
 * @param metal in the order of the metals
 * @param who   whose power it is
 * @param at    where it happens, or where it goes
 */
public record MetalEffectPayload(int what, int metal, int who, Vector3f at) implements CustomPacketPayload {
    /** A crystal leaves the back of its owner towards a foe. */
    public static final int SHOT = 0;
    /** A crystal is left standing, and breaks. */
    public static final int CRYSTAL = 1;
    /** What was left standing goes off. */
    public static final int BURST = 2;
    /** The shield holds a blow. */
    public static final int SHIELD = 3;
    /** The decree holds a death. */
    public static final int DECREE = 4;

    public static final Type<MetalEffectPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "metal_effect"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MetalEffectPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, MetalEffectPayload::what,
        ByteBufCodecs.VAR_INT, MetalEffectPayload::metal,
        ByteBufCodecs.VAR_INT, MetalEffectPayload::who,
        ByteBufCodecs.VECTOR3F, MetalEffectPayload::at,
        MetalEffectPayload::new);

    public static void send(int what, int metal, Entity who, Vec3 at) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(who, new MetalEffectPayload(what, metal, who.getId(), at.toVector3f()));
    }

    public static void handleOnClient(MetalEffectPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ArmorEffects.play(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
