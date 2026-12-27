package io.github.felipebfranco.soberania.bridge.npc;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/** What an NPC says may be written out in its file or be a key of this mod's language files, read by each player's game. */
public final class NpcTexts {
    private static final String PREFIX = "soberania_bridge.npc.";

    private NpcTexts() {}

    static boolean isKey(String text) {
        return text.startsWith(PREFIX);
    }

    /** The name to send to a player: still a key when it is one, because the server only knows English. */
    public static String name(Component name) {
        return name.getContents() instanceof TranslatableContents key && isKey(key.getKey()) ? key.getKey() : name.getString();
    }

    /** The text as the player reads it. Only on the client. */
    public static String read(String text) {
        return isKey(text) ? Component.translatable(text).getString() : ItemNames.read(text);
    }
}
