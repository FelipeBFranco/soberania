package io.github.felipebfranco.soberania.bridge.client;

/** Plain checks, no test library: runs with {@code gradlew check}. */
public final class QuestPageTest {
    public static void main(String[] args) {
        same(5, center(0, 10, 200), "a page that fits stays in the middle");
        same(-0.4 + 10, center(0, 50, 200), "a big page opens at its beginning");
        same(-7.4 + 10, center(-7, 43, 200), "wherever it begins");
        System.out.println("QuestPage: 3 verificações, todas certas.");
    }

    /** Ten pixels for each unit, forty empty units on each side. */
    private static double center(double min, double max, double screen) {
        return QuestPage.center(min - 40, max + 40, screen, (max - min + 80) * 10, 40);
    }

    private static void same(double expected, double got, String what) {
        if (Math.abs(expected - got) > 1e-9) throw new AssertionError(what + ": " + expected + " and not " + got);
    }
}
