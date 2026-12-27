package io.github.felipebfranco.soberania.bridge.adaptability;

import net.minecraft.nbt.CompoundTag;

import java.util.Comparator;
import java.util.List;

/**
 * What a bearer learned, as it is saved with the player. Something fully learned is never forgotten here, nor pushed out by newer
 * lessons: it is one short line, and there are only so many kinds of attack and creature. Lessons left halfway are the ones that could
 * pile up, so only the latest of those stay.
 */
public final class Lessons {
    /** Turns until something is fully learned. */
    public static final int TURNS = 4;
    /** Lessons left halfway, in each book. */
    static final int HALFWAY_KEPT = 256;

    private static final String COUNT = "giros";
    private static final String WHEN = "quando";

    private Lessons() {}

    public static int turns(CompoundTag root, String book, String what) {
        return Math.clamp(root.getCompound(book).getCompound(what).getInt(COUNT), 0, TURNS);
    }

    public static boolean knows(CompoundTag root, String book, String what) {
        return turns(root, book, what) >= TURNS;
    }

    /** One more turn, unless the last one was just now. Returns how far it got, or 0 if nothing changed. */
    public static int learn(CompoundTag root, String book, String what, int step, int lessonTicks, long now) {
        int turns = turns(root, book, what);
        if (turns >= TURNS) return 0;
        CompoundTag pages = root.getCompound(book);
        CompoundTag page = pages.getCompound(what);
        long since = now - page.getLong(WHEN);
        if (turns > 0 && since >= 0 && since < lessonTicks) return 0;

        int learned = Math.min(TURNS, turns + step);
        page.putInt(COUNT, learned);
        if (learned < TURNS) page.putLong(WHEN, now);
        else page.remove(WHEN);
        pages.put(what, page);
        if (turns == 0) dropOldest(pages);
        root.put(book, pages);
        return learned;
    }

    private static void dropOldest(CompoundTag pages) {
        if (pages.size() <= HALFWAY_KEPT) return;
        List<String> halfway = pages.getAllKeys().stream().filter(key -> pages.getCompound(key).getInt(COUNT) < TURNS)
            .sorted(Comparator.comparingLong((String key) -> pages.getCompound(key).getLong(WHEN)).reversed()).toList();
        halfway.stream().skip(HALFWAY_KEPT).forEach(pages::remove);
    }
}
