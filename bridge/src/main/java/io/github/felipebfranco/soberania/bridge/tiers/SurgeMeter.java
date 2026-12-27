package io.github.felipebfranco.soberania.bridge.tiers;

/** The gauge of a set and the special state it opens. Plain numbers, so that it can be checked without the game. */
final class SurgeMeter {
    static final float FULL = 100;
    /** From full to empty, once it starts to cool: ten seconds. */
    private static final float COOLS = 0.5F;

    private float charge;
    /** Ticks left of the special state. */
    private int surge;
    /** Ticks until it starts to cool. */
    private int warm;

    SurgeMeter(float charge, int surge) {
        this.charge = Math.clamp(charge, 0, FULL);
        this.surge = Math.max(0, surge);
    }

    float charge() {
        return charge;
    }

    int surge() {
        return surge;
    }

    /** Says whether this was the drop that filled it. While the state lasts nothing comes in. */
    boolean gain(double amount, int lasts) {
        if (surge > 0 || amount <= 0) return false;
        charge = (float) Math.min(FULL, charge + amount);
        warm = lasts;
        return charge >= FULL;
    }

    void open(int ticks) {
        surge = ticks;
        charge = 0;
    }

    void empty() {
        charge = 0;
        surge = 0;
        warm = 0;
    }

    /** One tick. Says whether the state ended in it. */
    boolean tick() {
        if (surge > 0) return --surge == 0;
        if (warm > 0) warm--;
        else if (charge > 0) charge = Math.max(0, charge - COOLS);
        return false;
    }
}
