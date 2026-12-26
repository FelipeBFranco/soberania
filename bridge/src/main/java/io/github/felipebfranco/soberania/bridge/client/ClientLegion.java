package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.network.LegionPayload;
import io.github.felipebfranco.soberania.bridge.network.LegionPayload.Creature;
import io.github.felipebfranco.soberania.bridge.network.LegionStatePayload;
import io.github.felipebfranco.soberania.bridge.network.LegionStatePayload.Place;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/** What the server told this player about the player's own legion. Empty for who does not have the skill. */
public final class ClientLegion {
    private static final Place NOTHING = new Place(LegionStatePayload.EMPTY, 1, 0);

    private static List<Optional<Creature>> slots = List.of();
    private static List<Creature> book = List.of();
    private static List<Place> places = List.of();
    private static float strength = 1;
    private static int chosen;
    private static int clock;
    /** When the times in {@link #places} were true. */
    private static int since;
    /** The same for the creatures in {@link #book}. */
    private static int bookSince;

    private ClientLegion() {}

    public static void receive(LegionPayload payload) {
        slots = payload.slots();
        strength = payload.strength();
        payload.book().ifPresent(creatures -> {
            book = creatures;
            bookSince = clock;
        });
        if (slots.isEmpty()) clear();
        Minecraft minecraft = Minecraft.getInstance();
        if (payload.show()) minecraft.setScreen(new LegionScreen());
        else if (minecraft.screen instanceof LegionScreen screen) {
            if (slots.isEmpty()) screen.onClose();
            else screen.refresh();
        }
    }

    public static void receive(LegionStatePayload payload) {
        places = payload.places();
        chosen = payload.chosen();
        since = clock;
    }

    public static void refuse(Component why) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof LegionScreen screen) screen.refuse(why);
        else if (minecraft.player != null) minecraft.player.displayClientMessage(why, true);
    }

    static void clear() {
        slots = List.of();
        book = List.of();
        places = List.of();
        strength = 1;
        chosen = 0;
        ShadowPortraits.clear();
    }

    static void tick() {
        clock++;
    }

    static int clock() {
        return clock;
    }

    static int size() {
        return slots.size();
    }

    @Nullable
    static Creature in(int slot) {
        return slot < 0 || slot >= slots.size() ? null : slots.get(slot).orElse(null);
    }

    static Place place(int slot) {
        return slot < 0 || slot >= places.size() ? NOTHING : places.get(slot);
    }

    static int waitOf(int slot) {
        return Math.max(0, place(slot).ticks() - (clock - since));
    }

    static int lockOf(Creature creature) {
        return Math.max(0, creature.lockTicks() - (clock - bookSince));
    }

    static int chosen() {
        return chosen;
    }

    /** Shown at once; the server says the same right after. */
    static void choose(int slot) {
        chosen = slot;
    }

    static float strength() {
        return strength;
    }

    static List<Creature> book() {
        return book;
    }

    static Component nameOf(Creature creature) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(creature.id()).map(type -> type.getDescription()).orElseGet(() -> Component.literal(creature.id().toString()));
    }
}
