package io.github.felipebfranco.soberania.bridge.npc.shop;

import java.util.Arrays;

/**
 * The arithmetic of the capital's shops, in bronze coins. Nothing here knows the game.
 * What a player sells fills a tank as big as three daily quotas: the first pays the full price, the second less, the third little, and
 * a full tank buys no more. Each day drains one quota. So whoever brings a bit of everything earns more than who empties a farm in one stall.
 */
public final class Prices {
    /** Bronze, silver, gold and stellar gold, as the capital's money changer has always counted them. */
    static final int[] COINS = {1, 10, 250, 2500};
    /** Part of the price paid in each quota, in hundredths. */
    static final int[] STEPS = {100, 70, 40};

    private Prices() {}

    /** What was done: how many lots, for how much. */
    public record Deal(int lots, int coins) {
        static final Deal NONE = new Deal(0, 0);
    }

    /** Which step the next lot falls in. {@code STEPS.length} when the stall wants no more. */
    static int step(int sold, int quota) {
        return Math.min(STEPS.length, sold / quota);
    }

    /** What the next lot is worth. Never less than one coin, and zero when nobody wants it. */
    static int paid(int price, int sold, int quota) {
        int step = step(sold, quota);
        return step == STEPS.length ? 0 : Math.max(1, price * STEPS[step] / 100);
    }

    /** How many lots the stall still takes today. */
    static int room(int sold, int quota) {
        return Math.max(0, quota * STEPS.length - sold);
    }

    /** The player sells up to {@code lots}, while the stall has a use for them and coins to pay. */
    static Deal sell(int price, int sold, int quota, int lots, int purse) {
        int done = 0, coins = 0;
        while (done < lots) {
            int next = paid(price, sold + done, quota);
            if (next == 0 || coins + next > purse) break;
            coins += next;
            done++;
        }
        return new Deal(done, coins);
    }

    /** The player buys up to {@code lots}, while there is stock and money. */
    static Deal buy(int price, int bought, int stock, int lots, long money) {
        int most = Math.min(lots, Math.max(0, stock - bought));
        most = (int) Math.min(most, money / price);
        return most <= 0 ? Deal.NONE : new Deal(most, most * price);
    }

    /** What is left in the tank after some days. */
    static int drained(int sold, int quota, long days) {
        return (int) Math.max(0, sold - quota * Math.max(0, days));
    }

    public static long worth(int[] coins) {
        long total = 0;
        for (int i = 0; i < COINS.length; i++) total += (long) coins[i] * COINS[i];
        return total;
    }

    /** The coins left after paying: small ones go first, and one bigger coin is broken if they do not add up. Null when there is not enough. */
    static int[] pay(int[] coins, int price) {
        if (worth(coins) < price) return null;
        int[] left = coins.clone();
        int due = price;
        for (int i = 0; i < COINS.length; i++) {
            int used = Math.min(left[i], due / COINS[i]);
            left[i] -= used;
            due -= used * COINS[i];
        }
        if (due == 0) return left;
        for (int i = 0; i < COINS.length; i++) {
            if (left[i] == 0 || COINS[i] < due) continue;
            left[i]--;
            int[] change = coins(COINS[i] - due);
            for (int j = 0; j < change.length; j++) left[j] += change[j];
            return left;
        }
        // Only small ones left, each less than what is due: cannot happen, because every coin that fits was already used.
        throw new IllegalStateException(Arrays.toString(coins) + " for " + price);
    }

    /** An amount in as few coins as possible. */
    public static int[] coins(int amount) {
        int[] coins = new int[COINS.length];
        for (int i = COINS.length - 1; i >= 0; i--) {
            coins[i] = amount / COINS[i];
            amount %= COINS[i];
        }
        return coins;
    }
}
