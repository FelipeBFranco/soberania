package io.github.felipebfranco.soberania.bridge.tiers;

/** The powers of the tools without the game: the engine heats, holds and cools; the special blow comes at the right time. */
public final class ToolRulesTest {
    private static int checks;

    public static void main(String[] args) {
        engine();
        blows();
        area();
        check(ToolRules.shove(2, 0.25) == 1.5 && ToolRules.shove(2, 1) == 0 && ToolRules.shove(2, 3) == 0, "quem resiste não voa");
        System.out.println("Poderes das ferramentas: " + checks + " verificações, todas certas.");
    }

    private static void engine() {
        ToolRules.Heat heat = new ToolRules.Heat();
        check(heat.level() == 0, "começa frio");
        long now = 100;
        for (int i = 0; i < 9; i++) check(heat.broke(now++, 10), "cada bloco esquenta");
        check(heat.level() > 0.89 && heat.level() < 0.91, "nove de dez blocos");
        check(!heat.broke(now - 1, 10), "muitos blocos no mesmo tique contam como um");
        heat.broke(now, 10);
        check(heat.level() == 1 && !heat.broke(now + 1, 10) && heat.level() == 1, "tem limite");
        now++;
        check(!heat.rests(now + 60, 3, 4), "três segundos parado ainda está quente");
        heat.digs(now + 200);
        check(!heat.rests(now + 260, 3, 4) && heat.level() == 1, "cavar bloco duro segura o calor");
        now += 261;
        int steps = 0;
        while (heat.level() > 0) {
            check(heat.rests(now += 4, 3, 4), "esfria");
            steps++;
        }
        check(steps * 4 == ToolRules.COOLING, "apaga em dois segundos");
    }

    private static void area() {
        check(ToolRules.lowest(65, 64, 1) == 64 && ToolRules.lowest(64, 64, 1) == 64 && ToolRules.lowest(65, 64, 2) == 64, "não cava embaixo dos pés");
        check(ToolRules.lowest(70, 64, 2) == 68, "no alto, em volta da mira");
        check(ToolRules.lowest(62, 64, 1) == 61, "abaixo dos pés, em volta da mira");
        // Everything on, then smaller and smaller, then the same with the ore as it is.
        for (int widest = 0; widest <= 2; widest++) {
            for (boolean smelts : new boolean[]{true, false}) {
                int off = 0, states = (widest + 1) * (smelts ? 2 : 1);
                for (int i = 0; i < states; i++) {
                    check(ToolRules.reach(widest, off) == widest - i % (widest + 1), "tamanho da área");
                    check((off & 1) == (smelts && i > widest ? 1 : 0), "fundir");
                    off = ToolRules.nextMode(smelts, widest, off);
                }
                check(off == 0, "volta ao começo");
            }
        }
    }

    private static void blows() {
        ToolRules.Blows blows = new ToolRules.Blows();
        StringBuilder seen = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            seen.append(blows.isSpecial(i * 20, 4) ? 'M' : '.');
            blows.hurt();
        }
        check(seen.toString().equals("...M...M...M"), "a cada quarto golpe: " + seen);
        // Three in one swing are one blow, and all of them take the special one.
        blows = new ToolRules.Blows();
        for (int swing = 0; swing < 4; swing++) {
            for (int target = 0; target < 3; target++) {
                check(blows.isSpecial(swing * 20, 4) == (swing == 3), "golpe em área");
                check(blows.hurt() == (target == 0), "só o primeiro alvo conta");
            }
        }
        check(!blows.isSpecial(100, 4), "recomeça");
        // A blow that hurts nobody neither counts nor spends the special one.
        blows = new ToolRules.Blows();
        for (int i = 0; i < 3; i++) {
            blows.isSpecial(i * 20, 4);
            blows.hurt();
        }
        check(blows.isSpecial(100, 4) && blows.isSpecial(120, 4), "o especial espera acertar");
        check(new ToolRules.Blows().isSpecial(5, 1), "um em um");
    }

    private static void check(boolean right, String what) {
        checks++;
        if (!right) throw new AssertionError(what);
    }
}
