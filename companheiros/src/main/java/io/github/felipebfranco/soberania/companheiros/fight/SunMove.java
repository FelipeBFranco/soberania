package io.github.felipebfranco.soberania.companheiros.fight;

/** What the Okami of the temple can do. The clips and their moments come from arte/chefe.py. */
public enum SunMove {
    /** Between moves: walks after its target. */
    NONE(null, null, 0, 0, 0, 1, 0),
    /** Opens every phase; nothing hurts it meanwhile. */
    ROAR("rugido", "disco_dispara", 0, 0, 50, 1, 0),
    /** Crouches, pounces on the spot it marked and bites there. */
    BITE("mira", null, 22, 16, 18, 1, 0),
    /** Crouches and jumps beside the altar, before the moves that everybody has to see. */
    LEAP("mira", null, 10, 10, 16, 1, 0),
    /** From the third phase on, several in a row. */
    CHARGE("mira", null, 24, 15, 20, 1, 3),
    SWEEP("varrida", "disco_varrida", 26, 22, 20, 1, 3),
    /** The blow is the first call; each sword has its own warning. */
    RAIN("uivo", "disco_dispara", 12, 12, 34, 2, 3),
    /** From the second phase on, swords fall with it. */
    WAVE("onda", null, 24, 15, 24, 2, 3),
    /** Lasts until broken or until the time in the config is over. */
    SHIELD("uivo", "disco_dispara", 0, 0, Integer.MAX_VALUE, 3, 0),
    /** The shield broke: stands dizzy and open to every blow. */
    STUN(null, null, 0, 0, 100, 3, 0),
    SUN("explosao", "disco_explosao", 64, 60, 14, 4, 0);

    /** Animations of the body and of the disc; null for none. */
    public final String clip, disc;
    /** Ticks from the warning to the blow in the first phase, and the least it ever gets to; ticks after the blow. */
    public final int blow, least, tail;
    public final int firstPhase;
    /** Chance of being drawn against the others; 0 is never drawn, the fight calls it at its moment. */
    public final int weight;

    SunMove(String clip, String disc, int blow, int least, int tail, int firstPhase, int weight) {
        this.clip = clip;
        this.disc = disc;
        this.blow = blow;
        this.least = least;
        this.tail = tail;
        this.firstPhase = firstPhase;
        this.weight = weight;
    }

    /** Ticks between the warning and the blow. */
    public int warning(int phase, double difficulty) {
        return blow == 0 ? 0 : this == LEAP || this == RAIN ? blow : SunRules.warning(blow, least, phase, difficulty);
    }

    /** Draws a move of the phase other than the last one. roll goes from 0 to 1. */
    public static SunMove draw(int phase, SunMove last, double roll) {
        int total = 0;
        for (SunMove move : values()) if (fits(move, phase, last)) total += move.weight;
        double left = roll * total;
        SunMove chosen = NONE;
        for (SunMove move : values()) {
            if (!fits(move, phase, last)) continue;
            chosen = move;
            left -= move.weight;
            if (left < 0) break;
        }
        return chosen;
    }

    private static boolean fits(SunMove move, int phase, SunMove last) {
        return move.weight > 0 && move.firstPhase <= phase && move != last;
    }
}
