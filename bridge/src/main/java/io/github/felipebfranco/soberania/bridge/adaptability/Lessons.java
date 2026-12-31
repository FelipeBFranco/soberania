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
    /** Turns until something is fully learned, unless the lesson says otherwise. */
    public static final int TURNS = 4;
    /** Lessons left halfway, in each book. */
    static final int HALFWAY_KEPT = 256;

    private static final String COUNT = "giros";
    private static final String WHEN = "quando";
    /** Out of how many turns. Not written for the usual number, which is also what older versions meant. */
    private static final String OF = "de";

    private Lessons() {}

    public static int turns(CompoundTag root, String book, String what) {
        return turns(root.getCompound(book).getCompound(what));
    }

    /** From 0 to 1. */
    public static double progress(CompoundTag root, String book, String what) {
        CompoundTag page = root.getCompound(book).getCompound(what);
        return turns(page) / (double) of(page);
    }

    private static int turns(CompoundTag page) {
        return Math.clamp(page.getInt(COUNT), 0, of(page));
    }

    private static int of(CompoundTag page) {
        return page.contains(OF) ? Math.max(1, page.getInt(OF)) : TURNS;
    }

    private static boolean isComplete(CompoundTag page) {
        return turns(page) >= of(page);
    }

    public static boolean knows(CompoundTag root, String book, String what) {
        return isComplete(root.getCompound(book).getCompound(what));
    }

    /** The usual number of turns. */
    public static int learn(CompoundTag root, String book, String what, int step, int lessonTicks, long now) {
        return learn(root, book, what, TURNS, step, lessonTicks, now);
    }

    /**
     * One more turn out of {@code of}, unless the last one was just now. Returns how far it got, or 0 if nothing changed. What was fully
     * learned stays so, and what was halfway stays as far, even if it now takes more turns than when it began.
     */
    public static int learn(CompoundTag root, String book, String what, int of, int step, int lessonTicks, long now) {
        CompoundTag pages = root.getCompound(book);
        CompoundTag page = pages.getCompound(what);
        if (isComplete(page)) return 0;
        int turns = turns(page) * of / of(page);
        long since = now - page.getLong(WHEN);
        if (turns > 0 && since >= 0 && since < lessonTicks) return 0;

        int learned = Math.min(of, turns + step);
        page.putInt(COUNT, learned);
        if (of == TURNS) page.remove(OF);
        else page.putInt(OF, of);
        if (learned < of) page.putLong(WHEN, now);
        else page.remove(WHEN);
        pages.put(what, page);
        if (turns == 0) dropOldest(pages);
        root.put(book, pages);
        return learned;
    }

    private static void dropOldest(CompoundTag pages) {
        if (pages.size() <= HALFWAY_KEPT) return;
        List<String> halfway = pages.getAllKeys().stream().filter(key -> !isComplete(pages.getCompound(key)))
            .sorted(Comparator.comparingLong((String key) -> pages.getCompound(key).getLong(WHEN)).reversed()).toList();
        halfway.stream().skip(HALFWAY_KEPT).forEach(pages::remove);
    }
}
