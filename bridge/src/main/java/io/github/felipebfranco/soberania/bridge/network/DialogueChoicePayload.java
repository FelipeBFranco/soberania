package io.github.felipebfranco.soberania.bridge.network;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.npc.NpcDialogue;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The answer the player picked. The server checks it against what it offered. */
public record DialogueChoicePayload(int entityId, int option) implements CustomPacketPayload {
    public static final Type<DialogueChoicePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "dialogue_choice"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DialogueChoicePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, DialogueChoicePayload::entityId,
        ByteBufCodecs.VAR_INT, DialogueChoicePayload::option,
        DialogueChoicePayload::new);

    public static void handleOnServer(DialogueChoicePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) NpcDialogue.choose(player, payload.entityId(), payload.option());
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
