package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.ClientLegion;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.Optional;

/**
 * Who is in the slots, and the collection when the screen is open.
 *
 * @param strength how much stronger the shadows are than in life
 * @param slots    one for each slot the player has; empty for who lost the skill
 * @param book     every creature of the collection, or nothing when it did not need to go
 * @param show     opens the screen
 */
public record LegionPayload(float strength, List<Optional<Creature>> slots, Optional<List<Creature>> book, boolean show) implements CustomPacketPayload {
    public static final LegionPayload NONE = new LegionPayload(1, List.of(), Optional.empty(), false);

    /** The look only goes with who is in a slot. */
    public record Creature(ResourceLocation id, float life, float blow, double ep, boolean boss, int cost, int restTicks, int lockTicks, int kills, CompoundTag look) {
        static final StreamCodec<RegistryFriendlyByteBuf, Creature> STREAM_CODEC = StreamCodec.of(
            (buffer, creature) -> {
                buffer.writeResourceLocation(creature.id);
                buffer.writeFloat(creature.life);
                buffer.writeFloat(creature.blow);
                buffer.writeDouble(creature.ep);
                buffer.writeBoolean(creature.boss);
                buffer.writeVarInt(creature.cost);
                buffer.writeVarInt(creature.restTicks);
                buffer.writeVarInt(creature.lockTicks);
                buffer.writeVarInt(creature.kills);
                buffer.writeNbt(creature.look);
            },
            buffer -> new Creature(buffer.readResourceLocation(), buffer.readFloat(), buffer.readFloat(), buffer.readDouble(), buffer.readBoolean(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), orEmpty(buffer.readNbt())));

        private static CompoundTag orEmpty(CompoundTag tag) {
            return tag == null ? new CompoundTag() : tag;
        }
    }

    public static final Type<LegionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "legion"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LegionPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.FLOAT, LegionPayload::strength,
        ByteBufCodecs.optional(Creature.STREAM_CODEC).apply(ByteBufCodecs.list()), LegionPayload::slots,
        ByteBufCodecs.optional(Creature.STREAM_CODEC.apply(ByteBufCodecs.list())), LegionPayload::book,
        ByteBufCodecs.BOOL, LegionPayload::show,
        LegionPayload::new);

    public static void handleOnClient(LegionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientLegion.receive(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
