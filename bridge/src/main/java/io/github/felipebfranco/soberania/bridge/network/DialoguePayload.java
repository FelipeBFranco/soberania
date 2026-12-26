package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.DialogueScreen;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/** What an NPC says and the answers to choose from. No answers means "close the window". */
public record DialoguePayload(int entityId, String speaker, String text, List<String> options) implements CustomPacketPayload {
    public static final DialoguePayload CLOSE = new DialoguePayload(-1, "", "", List.of());
    public static final Type<DialoguePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "dialogue"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DialoguePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, DialoguePayload::entityId,
        ByteBufCodecs.STRING_UTF8, DialoguePayload::speaker,
        ByteBufCodecs.STRING_UTF8, DialoguePayload::text,
        ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), DialoguePayload::options,
        DialoguePayload::new);

    public static void handleOnClient(DialoguePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> DialogueScreen.receive(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
