package io.github.felipebfranco.soberania.bridge.nations;

import java.util.UUID;

/**
 * A war two player kingdoms agreed to. Both put the same stake in; the side that defeats more people of the other takes it all.
 * No block breaks and nobody loses an item.
 */
final class KingdomWar {
    static final int CHALLENGED = 0;
    static final int FOUGHT = 1;
    static final long NOT_YET = -1;

    /** Nations, the side that challenged first. */
    final int[] sides;
    /** Who paid each stake, and so who gets the money back. */
    final UUID[] payers;
    final int stake;
    final int[] points = new int[2];
    int state = CHALLENGED;
    /** Game time: when the fighting starts, and when the challenge or the war ends. */
    long starts;
    long ends;
    /** Game time each side last had someone online. */
    final long[] seen = new long[2];

    KingdomWar(int challenger, int challenged, UUID payer, UUID otherPayer, int stake, long ends) {
        sides = new int[] {challenger, challenged};
        payers = new UUID[] {payer, otherPayer};
        this.stake = stake;
        this.ends = ends;
    }

    boolean involves(int nation) {
        return sides[0] == nation || sides[1] == nation;
    }

    boolean isFighting(long now) {
        return state == FOUGHT && now >= starts && now < ends;
    }
}
