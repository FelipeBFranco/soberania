package io.github.felipebfranco.soberania.bridge.mission;

import io.github.felipebfranco.soberania.bridge.adaptability.Place;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

/**
 * What the quest book asks for and no trigger of the game can see. Each one is an advancement without a screen, in {@code soberania-data},
 * given again whenever the player's own data says so: whoever did it before the quest existed gets it on the next look.
 */
public final class Feats {
    private static final int[] KINDS = {1, 10, 50};
    /** What a kind of creature is worth to whoever mastered the skill. Saved with each kind. */
    private static final double WHOLE = 1.25 - 1e-6;
    private static final int STALLS = 5;

    private Feats() {}

    /** @param kinds the species already absorbed, and how much of each */
    public static void absorbed(ServerPlayer player, CompoundTag kinds) {
        for (int many : KINDS) if (kinds.size() >= many) give(player, "adaptabilidade/absorver_" + many);
        if (kinds.getAllKeys().stream().anyMatch(kind -> kinds.getDouble(kind) >= WHOLE)) give(player, "adaptabilidade/absorver_tudo");
    }

    /**
     * @param places  what the player is adapted to, one bit for each {@link Place}
     * @param enabled what can be learned in this world
     */
    public static void adapted(ServerPlayer player, int places, int enabled) {
        for (Place place : Place.values()) if ((places & 1 << place.ordinal()) != 0) give(player, "adaptabilidade/lugar_" + place.name().toLowerCase(Locale.ROOT));
        if (enabled != 0 && (places & enabled) == enabled) give(player, "adaptabilidade/lugar_todos");
    }

    /** @param stall who bought from the player, and {@code stalls} how many different ones did it today */
    public static void sold(ServerPlayer player, ResourceLocation stall, int stalls) {
        give(player, "feira/venda");
        give(player, "feira/" + stall.getPath());
        if (stalls >= STALLS) give(player, "feira/cinco_compradores");
    }

    public static void bought(ServerPlayer player, ResourceLocation stall) {
        give(player, "feira/compra");
        give(player, "feira/" + stall.getPath());
    }

    /** One that no file describes is one that no quest asks for. */
    private static void give(ServerPlayer player, String name) {
        Missions.award(player, ResourceLocation.fromNamespaceAndPath("soberania", name));
    }
}
