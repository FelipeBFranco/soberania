package io.github.felipebfranco.soberania.bridge.tiers;

import io.github.felipebfranco.soberania.bridge.tiers.Vein.Spot;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

/** The kingdom's metals without the game: the ladder only goes up, and veins stay inside untouched rock. */
public final class TierRulesTest {
    private static int checks;

    public static void main(String[] args) {
        ladder();
        veins();
        System.out.println("Metais do reino: " + checks + " verificações, todas certas.");
    }

    private static void ladder() {
        RoyalMetal[] metals = RoyalMetal.values();
        for (int i = 1; i < metals.length; i++) {
            RoyalMetal below = metals[i - 1], above = metals[i];
            check(above.tool.speed() > below.tool.speed() && above.tool.damage() > below.tool.damage() && above.tool.uses() > below.tool.uses(), above + " melhora a ferramenta");
            check(above.armor.total() > below.armor.total() && above.armor.toughness() > below.armor.toughness(), above + " melhora a armadura");
            check(above.perks.life() > below.perks.life() && above.perks.speed() > below.perks.speed(), above + " melhora os dons");
        }
        RoyalMetal top = metals[metals.length - 1];
        // The end of the pack: hihi'irokane adds 76 and protects 56; the Ruyi Jingu Bang adds 84; a chaotic pickaxe digs at 50.
        check(top.tool.damage() > 76 && top.tool.damage() <= 84 && RoyalMetal.CROWN.damage() <= 84, "o topo passa do hihi'irokane e não do resto");
        check(top.armor.total() > 56 && top.armor.total() <= 62, "a armadura do topo fica perto do hihi'irokane");
        check(RoyalMetal.CROWN.speed() <= 50, "o cetro não cava mais rápido que o caótico");
        check(4 * top.armor.knockback() <= 1, "resistência a empurrão até 100%");
        check(!metals[0].perks.elements() && top.perks.sovereign(), "os dons vêm em ordem");
    }

    private static void veins() {
        check(Vein.seed(1, 2, 3, 4) == Vein.seed(1, 2, 3, 4) && Vein.seed(1, 2, 3, 4) != Vein.seed(1, 3, 2, 4) && Vein.seed(1, 2, 3, 4) != Vein.seed(1, 2, 3, 5), "o mesmo chunk, o mesmo sorteio");
        int found = 0;
        for (int i = 0; i < 2000; i++) {
            List<Spot> vein = Vein.find(new Random(i), -60, -12, 4, spot -> true);
            if (!vein.isEmpty()) found++;
            check(vein.size() >= 2 && vein.size() <= 4 && new HashSet<>(vein).size() == vein.size(), "tamanho do veio");
            for (Spot spot : vein) check(spot.x() >= 1 && spot.x() <= 14 && spot.z() >= 1 && spot.z() <= 14 && spot.y() >= -60 && spot.y() <= -12, "dentro do chunk");
        }
        check(found == 2000, "pedra maciça sempre recebe veio");
        check(Vein.find(new Random(1), 0, 60, 4, spot -> false).isEmpty(), "sem pedra, sem veio");
        // A tunnel two wide: nothing in it, nor on its walls.
        for (int i = 0; i < 2000; i++) {
            for (Spot spot : Vein.find(new Random(i), 0, 20, 4, at -> !(at.x() >= 6 && at.x() <= 7 && at.y() >= 9 && at.y() <= 10))) {
                check(!(spot.x() >= 5 && spot.x() <= 8 && spot.y() >= 9 && spot.y() <= 10) && !(spot.x() >= 6 && spot.x() <= 7 && spot.y() >= 8 && spot.y() <= 11), "longe do túnel");
            }
        }
        // A wall one block thick, like the ones people build, never becomes ore.
        for (int i = 0; i < 500; i++) check(Vein.find(new Random(i), 0, 20, 4, at -> at.x() == 7 || at.x() == 8).isEmpty(), "parede fina fica como está");
    }

    private static void check(boolean right, String what) {
        checks++;
        if (!right) throw new AssertionError(what);
    }
}
