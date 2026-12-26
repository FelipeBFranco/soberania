package io.github.felipebfranco.soberania.bridge.nations.core;

/** Goods on the road between a colony and a nation. Only numbers: nothing walks the map. */
public final class Route {
    /** RESERVED: loaded, leaves at dawn. TRAVELLING: on the road. DELIVERED: arrived, waiting to be collected. PAID: over. */
    public enum State { RESERVED, TRAVELLING, DELIVERED, PAID }

    public final int id;
    public final int colony;
    public final int nation;
    /** True when the colony sells and gets coins back; false when it paid first and gets goods. */
    public final boolean selling;
    public final String item;
    /** Items on the road. */
    public final int count;
    /** Coins of the nation: to receive when selling, already paid when buying. */
    public final int coins;
    public State state = State.RESERVED;
    public int arrives;
    /** What was lost on the way, 0 to 1. */
    public double lost;

    public Route(int id, int colony, int nation, boolean selling, String item, int count, int coins) {
        this.id = id;
        this.colony = colony;
        this.nation = nation;
        this.selling = selling;
        this.item = item;
        this.count = count;
        this.coins = coins;
    }

    /** What the colony collects at the end. */
    public int payout() {
        return Math.max(1, (int) Math.floor((selling ? coins : count) * (1 - lost)));
    }
}
