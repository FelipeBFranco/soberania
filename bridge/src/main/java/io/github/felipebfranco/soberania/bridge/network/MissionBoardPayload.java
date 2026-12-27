package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.ClientMissions;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/** Every mission this player carries, whole each time: there are few, and they change little. */
public record MissionBoardPayload(List<Entry> missions) implements CustomPacketPayload {
    /** @param where what to do when it is complete: whom to talk to */
    public record Entry(String id, Component title, Component where, List<Line> lines) {
        static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Entry::id, ComponentSerialization.STREAM_CODEC, Entry::title, ComponentSerialization.STREAM_CODEC, Entry::where,
            Line.STREAM_CODEC.apply(ByteBufCodecs.list()), Entry::lines, Entry::new);

        public boolean isComplete() {
            for (Line line : lines) if (line.done < line.amount) return false;
            return true;
        }
    }

    public record Line(Component text, int done, int amount) {
        static final StreamCodec<RegistryFriendlyByteBuf, Line> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.STREAM_CODEC, Line::text, ByteBufCodecs.VAR_INT, Line::done, ByteBufCodecs.VAR_INT, Line::amount, Line::new);
    }

    public static final Type<MissionBoardPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "mission_board"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MissionBoardPayload> STREAM_CODEC =
        Entry.STREAM_CODEC.apply(ByteBufCodecs.list()).map(MissionBoardPayload::new, MissionBoardPayload::missions);

    public static void handleOnClient(MissionBoardPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientMissions.receive(payload.missions()));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
