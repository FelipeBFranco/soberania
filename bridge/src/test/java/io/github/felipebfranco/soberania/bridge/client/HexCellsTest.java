package io.github.felipebfranco.soberania.bridge.client;

import java.util.HashSet;
import java.util.Set;

/** The barrier's honeycomb: cells that do not overlap, always in the same places, and a wave that ends. */
public final class HexCellsTest {
    private static int checks;

    public static void main(String[] args) {
        Set<String> here = cells(100.3, 70.2, 6), beside = cells(101.1, 70.9, 6);
        check(here.size() > 90 && here.size() < 160, "quantidade de células: " + here.size());
        Set<String> both = new HashSet<>(here);
        both.retainAll(beside);
        check(both.size() > here.size() / 2, "as células não andam com quem olha");
        check(cells(-50.4, -60.1, 6).size() > 90, "do lado negativo do mundo");
        double[][] middles = new double[here.size() + 10][];
        int[] count = {0};
        HexCells.around(100.3, 70.2, 6, (u, v, away, row, column) -> middles[count[0]++] = new double[] {u, v});
        for (int i = 0; i < count[0]; i++)
            for (int j = 0; j < i; j++) check(Math.hypot(middles[i][0] - middles[j][0], middles[i][1] - middles[j][1]) > HexCells.SIZE * 1.7, "células separadas");
        for (double away = 0; away <= 9; away += 0.25) {
            float before = 0;
            for (double age = 0; age <= 26; age += 0.5) {
                float lit = HexCells.wave(away, age, 26, 8);
                check(lit >= 0 && lit <= 1, "brilho entre 0 e 1");
                before = Math.max(before, lit);
            }
            check(HexCells.wave(away, 26, 26, 8) == 0, "a onda acaba");
            check(away < 7 == before > 0.02 || away >= 7, "a onda chega a " + away);
        }
        for (double span = 0.3; span < 60; span += 0.3) {
            double wide = HexCells.radius(span), scale = HexCells.scale(wide);
            check(wide * 2 > Math.min(span, 40), "a onda passa das pontas de quem tem " + span);
            check(cells(10 / scale, 70 / scale, wide / scale).size() < 220, "favos demais para " + span);
        }
        System.out.println("Favos da barreira: " + checks + " verificações, todas certas.");
    }

    private static Set<String> cells(double u, double v, double radius) {
        Set<String> all = new HashSet<>();
        HexCells.around(u, v, radius, (cellU, cellV, away, row, column) -> check(all.add(row + " " + column) && away <= radius, "célula repetida"));
        return all;
    }

    private static void check(boolean right, String what) {
        checks++;
        if (!right) throw new AssertionError(what);
    }
}
