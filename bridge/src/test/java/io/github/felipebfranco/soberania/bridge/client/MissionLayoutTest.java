package io.github.felipebfranco.soberania.bridge.client;

import java.util.stream.IntStream;

/** The missions on every size of screen: between Tensura's bars and the chat, beside the abilities when they go that far, and none lost. */
public final class MissionLayoutTest {
    private static int checks;

    public static void main(String[] args) {
        int[][] windows = {{854, 480}, {1280, 720}, {1800, 1120}, {1920, 1080}, {2560, 1440}, {3456, 2234}};
        for (int[] window : windows) {
            for (int scale = 1; scale <= 6; scale++) {
                int height = window[1] / scale;
                // The game itself does not go further.
                if (window[0] / scale < 320 || height < 240) continue;
                for (int count = 1; count <= 9; count++) for (int tall : new int[] {24, 28, 41, 60}) for (int last = 0; last < count; last++) screen(height, count, tall, last);
            }
        }
        MissionLayout one = MissionLayout.fit(70, 115, 140, new int[] {41}, new int[] {0});
        check(!one.aside() && one.open()[0] && one.shown() == 1 && one.y()[0] == 70, "uma missão só fica aberta, encostada na borda");
        MissionLayout six = MissionLayout.fit(70, 115, 160, new int[] {28, 28, 28, 28, 28, 28}, new int[] {3, 0, 1, 2, 4, 5});
        check(six.shown() == 6 && six.aside() && !six.open()[0], "seis missões cabem em 480x270 quando o bate-papo deixa");
        System.out.println("Painel das missões: " + checks + " verificações, todas certas.");
    }

    private static void screen(int height, int count, int tall, int last) {
        int from = 70, side = height / 2 - 20, to = Math.max(height - 130, from + 40);
        int[] talls = IntStream.range(0, count).map(i -> tall).toArray();
        int[] first = IntStream.concat(IntStream.of(last), IntStream.range(0, count).filter(i -> i != last)).toArray();
        MissionLayout layout = MissionLayout.fit(from, side, to, talls, first);
        String where = count + " de " + tall + " em " + height + ", mexeu a " + last;
        check(layout.shown() >= 1 && layout.shown() <= count, "sempre mostra alguma: " + where);
        int at = from;
        for (int i = 0; i < layout.shown(); i++) {
            check(layout.y()[i] == at, "uma embaixo da outra: " + where);
            at += (layout.open()[i] ? tall : MissionLayout.SHORT) + MissionLayout.GAP;
        }
        check(layout.y()[layout.shown()] == at, "a conta das outras vem no fim: " + where);
        check(layout.bottom() <= to || layout.shown() == 1, "não entra no bate-papo: " + where + ", vai até " + layout.bottom());
        check(layout.aside() == layout.bottom() > side, "só encosta na borda acima das habilidades: " + where);
        for (int i = 0; i < count; i++) if (layout.open()[i]) check(layout.open()[last], "a que mexeu por último é a última a fechar: " + where);
    }

    private static void check(boolean right, String what) {
        checks++;
        if (!right) throw new AssertionError(what);
    }
}
