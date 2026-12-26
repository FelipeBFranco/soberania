package io.github.felipebfranco.soberania.bridge.client;

import java.util.Arrays;

/** The team panel on every size of screen: against the edge, whole, and over nothing. */
public final class LegionLayoutTest {
    private static int checks;
    private static final java.util.Set<String> away = new java.util.TreeSet<>();

    public static void main(String[] args) {
        int[][] windows = {{854, 480}, {1280, 720}, {1800, 1120}, {1920, 1080}, {2560, 1440}, {3456, 2234}};
        for (int[] window : windows) {
            for (int scale = 1; scale <= 6; scale++) {
                int width = window[0] / scale, height = window[1] / scale;
                // The game itself does not go further.
                if (width < 320 || height < 240) continue;
                for (int slots : new int[] {5, 7, 10}) for (int filled = 0; filled <= slots; filled++) for (int map : new int[] {4, minimap(window[0], window[1], scale)}) screen(width, height, slots, filled, map);
            }
        }
        away.stream().filter(where -> where.contains(" 5 de 5") || where.contains(" 7 de 7") || where.contains(" 10 de 10")).forEach(System.out::println);
        same("45s", LegionPanel.shortClock(45 * 20));
        same("12m", LegionPanel.shortClock(12 * 60 * 20));
        same("1h05", LegionPanel.shortClock(65 * 60 * 20));
        System.out.println("Lateral da Legião: " + checks + " verificações, todas certas.");
    }

    /** Xaero's own sums for its automatic size, and a line of writing. */
    private static int minimap(int width, int height, int scale) {
        int side = Math.min(width, height), zoom = side < 1500 ? 2 : side / 500;
        int size = Math.clamp(2 * (side / zoom) * 130 / 1080, 55, 250);
        return (size + 18) * zoom / scale + 12;
    }

    private static void screen(int width, int height, int slots, int filled, int map) {
        boolean[] creatures = new boolean[slots];
        Arrays.fill(creatures, 0, filled, true);
        LegionLayout layout = LegionLayout.fit(width, height / 2, map, height, creatures, slots - 1);
        String where = width + "x" + height + ", " + filled + " de " + slots + ", minimapa até " + map;
        check(layout.right() == width, "encosta na borda: " + where);
        int at = layout.top();
        for (int i = 0; i < slots; i++) {
            check(layout.y()[i] == at, "um colado no outro: " + where);
            check(!creatures[i] || layout.rows()[i] >= LegionLayout.SHORTEST && layout.rows()[i] <= LegionLayout.TALLEST, "altura do nicho: " + where);
            at += layout.rows()[i];
        }
        check(at == layout.bottom() && at + LegionLayout.FOOT <= height, "cabe na tela: " + where);
        int off = Math.abs((layout.top() - LegionLayout.CREST + at + LegionLayout.FOOT) / 2 - height / 2);
        if (off > LegionLayout.UNSEEN + 1) away.add(where + ", " + off + " fora do meio");
        check(off <= LegionLayout.UNSEEN + 1 || map > 4 && layout.top() - LegionLayout.CREST == map, "no meio da altura: " + where);
        if (map == 4) check(off <= LegionLayout.UNSEEN + 1, "sem minimapa, sempre no meio: " + where);
        check(layout.top() - LegionLayout.CREST >= map, "não sobe no minimapa: " + where + ", começa em " + layout.top());
        // The hotbar goes 91 to each side, and the hand or the attack mark 29 more.
        check(width - LegionPanel.WIDTH >= width / 2 + 120, "não toca na barra de itens: " + where);
        // Tensura's abilities, its bars and the chat stay on the left half.
        check(width - LegionPanel.WIDTH > width / 2, "fica na metade direita: " + where);
    }

    private static void same(String expected, String found) {
        check(expected.equals(found), "esperava " + expected + ", veio " + found);
    }

    private static void check(boolean right, String why) {
        checks++;
        if (!right) throw new AssertionError(why);
    }
}
