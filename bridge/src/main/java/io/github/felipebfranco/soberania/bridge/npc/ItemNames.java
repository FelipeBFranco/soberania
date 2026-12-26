package io.github.felipebfranco.soberania.bridge.npc;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Names of items inside sentences. A dedicated server only knows them in English, so it sends the id and each player's game reads the name. */
public final class ItemNames {
    private static final Pattern MARK = Pattern.compile("\\{item:([a-z0-9_.-]+:[a-z0-9_./-]+)}");

    private ItemNames() {}

    /** To be put in a sentence by the server. */
    public static String mark(Item item) {
        return "{item:" + BuiltInRegistries.ITEM.getKey(item) + "}";
    }

    /** The sentence as the player reads it. Only on the client. */
    public static String read(String sentence) {
        if (sentence.indexOf('{') < 0) return sentence;
        return MARK.matcher(sentence).replaceAll(found ->
            Matcher.quoteReplacement(BuiltInRegistries.ITEM.get(ResourceLocation.parse(found.group(1))).getDescription().getString()));
    }
}
