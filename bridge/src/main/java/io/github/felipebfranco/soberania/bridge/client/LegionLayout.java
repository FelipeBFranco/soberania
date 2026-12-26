package io.github.felipebfranco.soberania.bridge.client;

/**
 * Where each slot of the team goes: one piece, against the right edge of the screen and halfway down it. Plain numbers, so that it can be
 * checked without the game.
 *
 * @param right where the piece ends: the edge of the screen, or what is standing there
 * @param top   where the first slot starts; the crest goes over it
 * @param bottom where the last slot ends; the foot goes under it
 * @param y     the top of each slot
 * @param rows  how tall each one is
 */
record LegionLayout(int right, int top, int bottom, int[] y, int[] rows) {
    static final int CREST = 8, FOOT = 2;
    /** Under the small one it only shrinks when it would not fit at all. */
    static final int TALLEST = 20, SMALL = 14, SHORTEST = 11;
    /** An empty slot is only a mark on the frame. */
    static final int EMPTY = 5, EMPTY_CHOSEN = 10;
    /** So little off the middle that nobody sees it. */
    static final int UNSEEN = 6;

    /**
     * Shrinks a little to stay in the middle, and leaves it only when that is not enough.
     *
     * @param middle where its own middle should be
     * @param from   the first free line, below the minimap
     * @param to     the first one that is not
     */
    static LegionLayout fit(int right, int middle, int from, int to, boolean[] filled, int chosen) {
        int marks = 0, creatures = 0;
        for (int i = 0; i < filled.length; i++) {
            if (filled[i]) creatures++;
            else marks += i == chosen ? EMPTY_CHOSEN : EMPTY;
        }
        int around = CREST + marks + FOOT, tall = TALLEST;
        while (tall > SMALL && Math.abs(start(middle, from, to, around + tall * creatures) - (middle - (around + tall * creatures) / 2)) > UNSEEN) tall--;
        while (tall > SHORTEST && around + tall * creatures > to - from) tall--;
        int top = start(middle, from, to, around + tall * creatures) + CREST, at = top;
        int[] y = new int[filled.length], rows = new int[filled.length];
        for (int i = 0; i < filled.length; i++) {
            y[i] = at;
            rows[i] = filled[i] ? tall : i == chosen ? EMPTY_CHOSEN : EMPTY;
            at += rows[i];
        }
        return new LegionLayout(right, top, at, y, rows);
    }

    private static int start(int middle, int from, int to, int whole) {
        return Math.min(Math.max(middle - whole / 2, from), to - whole);
    }
}
