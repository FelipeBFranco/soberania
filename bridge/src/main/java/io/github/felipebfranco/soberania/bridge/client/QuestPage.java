package io.github.felipebfranco.soberania.bridge.client;

/** Where to look at when a chapter of the quest book opens. */
public final class QuestPage {
    /** Left free between the page and the edge of the screen, in quest units. */
    private static final double EDGE = 0.4;

    private QuestPage() {}

    /**
     * @param min    where the page starts, with the empty space before it
     * @param max    where it ends, with the empty space after it
     * @param screen pixels of screen there are for it
     * @param pixels pixels the whole page takes
     * @param empty  the empty space on each side
     * @return the middle of the page when it fits; otherwise the point that puts its beginning at the edge of the screen
     */
    public static double center(double min, double max, double screen, double pixels, double empty) {
        double half = screen / 2 * (max - min) / pixels;
        double start = min + empty - EDGE, end = max - empty + EDGE;
        return end - start <= half * 2 ? (start + end) / 2 : start + half;
    }
}
