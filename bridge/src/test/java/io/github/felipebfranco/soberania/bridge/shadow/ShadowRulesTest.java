package io.github.felipebfranco.soberania.bridge.shadow;

import io.github.felipebfranco.soberania.bridge.shadow.ShadowRules.Refusal;

import java.util.Arrays;
import java.util.Random;

/** Plain checks, no test library: runs with {@code gradlew check}. */
public final class ShadowRulesTest {
    private static int checks;

    public static void main(String[] args) {
        slots();
        strength();
        cost();
        times();
        share();
        shareNeverCreatesOrLosesDamage();
        refusals();
        clock();
        System.out.println("ShadowRules: " + checks + " verificações, todas certas.");
    }

    private static void slots() {
        same(5, ShadowRules.slots(false, false));
        same(7, ShadowRules.slots(true, false));
        same(10, ShadowRules.slots(true, true));
        same(10, ShadowRules.slots(false, true));
    }

    private static void strength() {
        near(1, ShadowRules.strength(0, 1000));
        near(1.25, ShadowRules.strength(500, 1000));
        near(1.5, ShadowRules.strength(1000, 1000));
        near(1.5, ShadowRules.strength(5000, 1000));
        near(1, ShadowRules.strength(-20, 1000));
        near(1, ShadowRules.strength(10, 0));
    }

    private static void cost() {
        near(30, ShadowRules.cost(0, 20, 1));
        near(110, ShadowRules.cost(2000, 20, 1));
        near(0, ShadowRules.cost(2000, 20, 0));
        near(220, ShadowRules.cost(2000, 20, 2));
        check(ShadowRules.cost(100_000, 500, 1) > ShadowRules.cost(1000, 20, 1), "forte custa mais");
        check(ShadowRules.cost(-5, -5, 1) >= 0, "nunca negativo");
    }

    private static void times() {
        same(60 * 20, ShadowRules.restTicks(4, 1));
        same(60 * 20, ShadowRules.restTicks(20, 1));
        same(90 * 20, ShadowRules.restTicks(60, 1));
        same(120 * 20, ShadowRules.restTicks(100, 1));
        same(180 * 20, ShadowRules.restTicks(200, 1));
        same(600 * 20, ShadowRules.restTicks(1.0E9, 1));
        same(3600 * 20, ShadowRules.lockTicks(4, 1));
        same(3600 * 20, ShadowRules.lockTicks(100, 1));
        same(5400 * 20, ShadowRules.lockTicks(200, 1));
        same(3 * 3600 * 20, ShadowRules.lockTicks(1.0E9, 1));
        same(3600 * 20, ShadowRules.lockTicks(100, 0));
        int before = 0;
        for (double life = 1; life < 100_000; life *= 1.3) {
            int now = ShadowRules.restTicks(life, 1);
            check(now >= before, "a recarga só cresce com a vida");
            check(ShadowRules.lockTicks(life, 1) >= 3600 * 20, "preso por uma hora ou mais");
            before = now;
        }
        near(1, ShadowRules.simpleBlow(3));
        near(2, ShadowRules.simpleBlow(20));
        near(20, ShadowRules.simpleBlow(10_000));
    }

    private static void share() {
        // 20 of damage: 10 for the shadows, 10 for the bearer.
        same(new float[] {2, 2, 2, 2, 2}, ShadowRules.share(20, new float[] {20, 20, 20, 20, 20}));
        near(10, ShadowRules.felt(20, ShadowRules.share(20, new float[] {20, 20, 20, 20, 20})));
        // The weak one dies and the others take what it could not.
        same(new float[] {1, 4.5F, 4.5F}, ShadowRules.share(20, new float[] {1, 20, 20}));
        // Not enough life for the half: what is left comes back to the bearer.
        same(new float[] {1, 2}, ShadowRules.share(20, new float[] {1, 2}));
        near(17, ShadowRules.felt(20, new float[] {1, 2}));
        // Empty and dead slots take nothing.
        same(new float[] {0, 5, 0, 5}, ShadowRules.share(20, new float[] {0, 20, -3, 20}));
        near(20, ShadowRules.felt(20, ShadowRules.share(20, new float[0])));
        near(20, ShadowRules.felt(20, ShadowRules.share(20, new float[] {0, 0})));
        same(new float[] {0}, ShadowRules.share(-4, new float[] {10}));
    }

    private static void shareNeverCreatesOrLosesDamage() {
        Random random = new Random(7);
        for (int round = 0; round < 20_000; round++) {
            float[] lives = new float[random.nextInt(ShadowRules.MAX_SLOTS + 1)];
            for (int i = 0; i < lives.length; i++) lives[i] = random.nextInt(4) == 0 ? 0 : random.nextFloat() * 300;
            float damage = random.nextFloat() * 1000;
            float[] taken = ShadowRules.share(damage, lives);
            float total = 0;
            for (int i = 0; i < lives.length; i++) {
                if (taken[i] < 0 || taken[i] > lives[i]) throw new AssertionError("parte impossível: " + taken[i] + " de " + lives[i]);
                total += taken[i];
            }
            float felt = ShadowRules.felt(damage, taken);
            if (Math.abs(total + felt - damage) > 0.01F) throw new AssertionError("dano sumiu ou apareceu: " + damage + " virou " + (total + felt));
            if (felt < damage / 2 - 0.01F) throw new AssertionError("o portador sentiu menos da metade");
        }
        checks += 20_000;
    }

    private static void refusals() {
        boolean[] none = new boolean[10];
        boolean[] bossInTwo = new boolean[10];
        bossInTwo[2] = true;
        same(null, ShadowRules.refuse(0, 5, false, false, false, false, false, none));
        same(Refusal.CLOSED, ShadowRules.refuse(5, 5, false, false, false, false, false, none));
        same(Refusal.CLOSED, ShadowRules.refuse(-1, 5, false, false, false, false, false, none));
        same(Refusal.SLOT_LOCKED, ShadowRules.refuse(0, 5, true, true, false, false, false, none));
        same(Refusal.SLOT_RESTING, ShadowRules.refuse(0, 5, false, true, false, false, false, none));
        same(Refusal.OUT, ShadowRules.refuse(0, 5, false, false, true, false, false, none));
        same(Refusal.CREATURE_LOCKED, ShadowRules.refuse(0, 5, false, false, false, true, false, none));
        same(Refusal.SECOND_BOSS, ShadowRules.refuse(0, 5, false, false, false, false, true, bossInTwo));
        same(null, ShadowRules.refuse(2, 5, false, false, false, false, true, bossInTwo));
        same(null, ShadowRules.refuse(0, 5, false, false, false, false, false, bossInTwo));
    }

    private static void clock() {
        same("0 s", ShadowRules.clock(0));
        same("1 s", ShadowRules.clock(1));
        same("45 s", ShadowRules.clock(45 * 20));
        same("2 min", ShadowRules.clock(61 * 20));
        same("1 h", ShadowRules.clock(3600 * 20));
        same("1 h 05", ShadowRules.clock(65 * 60 * 20));
    }

    private static void near(double expected, double found) {
        check(Math.abs(expected - found) < 1.0E-3, "esperava " + expected + ", veio " + found);
    }

    private static void same(float[] expected, float[] found) {
        boolean equal = expected.length == found.length;
        for (int i = 0; equal && i < found.length; i++) equal = Math.abs(expected[i] - found[i]) < 1.0E-3;
        check(equal, "esperava " + Arrays.toString(expected) + ", veio " + Arrays.toString(found));
    }

    private static void same(Object expected, Object found) {
        check(java.util.Objects.equals(expected, found), "esperava " + expected + ", veio " + found);
    }

    private static void check(boolean right, String why) {
        checks++;
        if (!right) throw new AssertionError(why);
    }
}
