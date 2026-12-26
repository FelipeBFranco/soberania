package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.ClientLegion;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/** How each slot is doing. Small, and only sent when something changed: the client counts the time by itself. */
public record LegionStatePayload(int chosen, List<Place> places) implements CustomPacketPayload {
    public static final byte EMPTY = 0, INSIDE = 1, OUT = 2, RESTING = 3, LOCKED = 4;
    /** Less than this much of a life is not worth a packet. */
    private static final float VISIBLE = 0.01F;

    /**
     * @param life  part of the whole
     * @param ticks until it can be used
     */
    public record Place(byte state, float life, int ticks) {
        static final StreamCodec<RegistryFriendlyByteBuf, Place> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BYTE, Place::state,
            ByteBufCodecs.FLOAT, Place::life,
            ByteBufCodecs.VAR_INT, Place::ticks,
            Place::new);
    }

    public static final Type<LegionStatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "legion_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LegionStatePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, LegionStatePayload::chosen,
        Place.STREAM_CODEC.apply(ByteBufCodecs.list()), LegionStatePayload::places,
        LegionStatePayload::new);

    /** The same to the eye. Time running is not a change. */
    public boolean looksLike(LegionStatePayload other) {
        if (chosen != other.chosen || places.size() != other.places.size()) return false;
        for (int i = 0; i < places.size(); i++) {
            Place now = places.get(i), before = other.places.get(i);
            if (now.state != before.state || Math.abs(now.life - before.life) >= VISIBLE || now.ticks > before.ticks) return false;
        }
        return true;
    }

    public static void handleOnClient(LegionStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientLegion.receive(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
