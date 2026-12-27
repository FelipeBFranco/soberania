package io.github.felipebfranco.soberania.bridge.client;

import java.util.Arrays;

/**
 * Where each mission goes, one under the other against the side of the screen. Plain numbers, so that it can be checked without the game.
 *
 * @param aside whether it had to stand beside the abilities, because it goes down as far as them
 * @param shown how many missions fit; the rest are only counted, in one more line
 * @param open  whether each one shows its objectives, or only its name and how much is done
 * @param y     the top of each one, and of the line that counts the rest
 */
record MissionLayout(boolean aside, int shown, boolean[] open, int[] y, int bottom) {
    static final int GAP = 2, SHORT = 13;

    /**
     * @param from  the first free line
     * @param side  the first one taken at the very edge
     * @param to    the first one taken everywhere
     * @param tall  how tall each mission is when open
     * @param first the missions from the one that matters most now to the one that matters least
     */
    static MissionLayout fit(int from, int side, int to, int[] tall, int[] first) {
        int count = tall.length, shown = count;
        boolean[] open = new boolean[count];
        Arrays.fill(open, true);
        for (int i = count - 1; i >= 0 && whole(tall, open, count) > to - from; i--) open[first[i]] = false;
        // The one line that counts the others is as tall as a closed mission.
        while (shown > 1 && whole(tall, open, shown) + (shown < count ? GAP + SHORT : 0) > to - from) shown--;
        int[] y = new int[shown + 1];
        int at = from;
        for (int i = 0; i < shown; i++) {
            y[i] = at;
            at += (open[i] ? tall[i] : SHORT) + GAP;
        }
        y[shown] = at;
        int bottom = shown < count ? at + SHORT : at - GAP;
        return new MissionLayout(bottom > side, shown, open, y, bottom);
    }

    private static int whole(int[] tall, boolean[] open, int count) {
        int whole = -GAP;
        for (int i = 0; i < count; i++) whole += (open[i] ? tall[i] : SHORT) + GAP;
        return whole;
    }
}
