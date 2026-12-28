package io.github.felipebfranco.soberania.bridge.npc.shop;

import java.util.Arrays;
import java.util.Random;

/** Coins never appear or vanish, prices only fall, and nobody empties a stall by selling a farm to it. No game running. */
public final class PricesTest {
    private static int checks;

    public static void main(String[] args) {
        Random random = new Random(11);
        for (int i = 0; i < 200_000; i++) {
            int[] coins = {random.nextInt(70), random.nextInt(40), random.nextInt(12), random.nextInt(3)};
            int price = 1 + random.nextInt(3000);
            int[] left = Prices.pay(coins, price);
            boolean enough = Prices.worth(coins) >= price;
            check(enough == (left != null), "pays when there is enough: " + Arrays.toString(coins) + " for " + price);
            if (left == null) continue;
            check(Prices.worth(coins) - price == Prices.worth(left), "exact: " + Arrays.toString(coins) + " for " + price + " left " + Arrays.toString(left));
            check(Arrays.stream(left).allMatch(n -> n >= 0), "no debt");
        }
        for (int amount : new int[] {0, 1, 9, 10, 249, 250, 2499, 2500, 98_765}) {
            int[] coins = Prices.coins(amount);
            check(Prices.worth(coins) == amount && coins[0] < 10 && coins[1] < 25 && coins[2] < 10, amount + " in few coins");
        }
        check(Arrays.equals(Prices.pay(new int[] {250, 0, 0, 0}, 1), new int[] {249, 0, 0, 0}), "small change is not melted");
        check(Arrays.equals(Prices.pay(new int[] {5, 3, 0, 0}, 12), new int[] {3, 2, 0, 0}), "a silver is broken");

        // The price falls in three steps and then nobody wants more.
        check(Prices.paid(20, 0, 4) == 20 && Prices.paid(20, 3, 4) == 20, "first quota in full");
        check(Prices.paid(20, 4, 4) == 14 && Prices.paid(20, 8, 4) == 8 && Prices.paid(20, 12, 4) == 0, "then less, then little, then nothing");
        check(Prices.paid(1, 11, 4) == 1, "never for free");
        check(Prices.sell(20, 0, 4, 999, 1_000_000).equals(new Prices.Deal(12, 80 + 56 + 32)), "a whole farm at once");
        check(Prices.sell(20, 0, 4, 999, 50).equals(new Prices.Deal(2, 40)), "no more than the purse");
        check(Prices.sell(20, 12, 4, 1, 1000).equals(Prices.Deal.NONE), "full");

        // Day after day: bringing one quota beats dumping all that is taken.
        int modest = 0, greedy = 0, modestTank = 0, greedyTank = 0;
        for (int day = 0; day < 30; day++) {
            Prices.Deal little = Prices.sell(20, modestTank, 4, 4, 9999), all = Prices.sell(20, greedyTank, 4, 999, 9999);
            modest += little.coins();
            greedy += all.coins();
            modestTank = Prices.drained(modestTank + little.lots(), 4, 1);
            greedyTank = Prices.drained(greedyTank + all.lots(), 4, 1);
        }
        check(modest > greedy * 3 / 2, "patience pays: " + modest + " against " + greedy);

        check(Prices.buy(30, 0, 5, 999, 100).equals(new Prices.Deal(3, 90)), "as many as the money buys");
        check(Prices.buy(30, 4, 5, 999, 1000).equals(new Prices.Deal(1, 30)), "as many as there are");
        check(Prices.buy(30, 5, 5, 1, 1000).equals(Prices.Deal.NONE) && Prices.buy(30, 0, 5, 1, 29).equals(Prices.Deal.NONE), "sold out, or too dear");
        check(Prices.drained(10, 4, -3) == 10 && Prices.drained(10, 4, 3) == 0, "a clock put back forgives nothing");
        System.out.println("Preços: " + checks + " verificações, todas certas.");
    }

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }
}
