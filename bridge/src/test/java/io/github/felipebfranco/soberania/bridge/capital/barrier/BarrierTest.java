package io.github.felipebfranco.soberania.bridge.capital.barrier;

import io.github.felipebfranco.soberania.bridge.capital.barrier.BarrierBox.Contact;
import io.github.felipebfranco.soberania.bridge.capital.barrier.BarrierBox.Side;
import io.github.felipebfranco.soberania.bridge.capital.barrier.MalignRule.Verdict;

import java.util.EnumSet;
import java.util.Set;

/** The barrier without the game: where its walls are met, and who it burns. */
public final class BarrierTest {
    private static int checks;

    private enum Trait { PLAYER, OURS, LISTED, ENEMY, MONSTER, NEUTRAL, GUARDIAN, ATTACKING, OWNED, RIDDEN }

    private record Someone(Set<Trait> traits) implements MalignRule.Suspect {
        @Override public boolean isPlayer() { return traits.contains(Trait.PLAYER); }
        @Override public boolean isOurs() { return traits.contains(Trait.OURS); }
        @Override public boolean isListed() { return traits.contains(Trait.LISTED); }
        @Override public boolean isEnemy() { return traits.contains(Trait.ENEMY); }
        @Override public boolean isMonster() { return traits.contains(Trait.MONSTER); }
        @Override public boolean isNeutral() { return traits.contains(Trait.NEUTRAL); }
        @Override public boolean isGuardian() { return traits.contains(Trait.GUARDIAN); }
        @Override public boolean isAttackingPeople() { return traits.contains(Trait.ATTACKING); }
        @Override public boolean isOwned() { return traits.contains(Trait.OWNED); }
        @Override public boolean isRidden() { return traits.contains(Trait.RIDDEN); }
    }

    public static void main(String[] args) {
        walls();
        rule();
        System.out.println("Barreira: " + checks + " verificações, todas certas.");
    }

    private static void walls() {
        // The plan of the capital with 8 blocks to spare.
        BarrierBox box = new BarrierBox(-8, -8, 265, 345);
        check(box.contains(0, 0) && box.contains(-8, 345) && !box.contains(-8.1, 0) && !box.contains(100, 345.1), "dentro e fora");
        check(near(box.gap(-18, 100), 10) && near(box.gap(100, 100), -108) && near(box.gap(-11, -12), 5), "distância até a parede");

        hit(box.crossing(-10, 70, 50, -6, 74, 50), -8, 72, 50, Side.WEST, "a pé pelo oeste");
        hit(box.crossing(270, 70, 50, 260, 70, 50), 265, 70, 50, Side.EAST, "pelo leste");
        hit(box.crossing(50, 70, -9, 50, 70, -7), 50, 70, -8, Side.NORTH, "pelo norte");
        hit(box.crossing(50, 70, 350, 50, 70, 340), 50, 70, 345, Side.SOUTH, "pelo sul");
        hit(box.crossing(50, -60, 350, 50, -60, 340), 50, -60, 345, Side.SOUTH, "cavando");
        hit(box.crossing(50, 900, 350, 50, 900, 340), 50, 900, 345, Side.SOUTH, "voando acima do céu");
        hit(box.crossing(-28, 80, 100, 400, 80, 100), -8, 80, 100, Side.WEST, "rápido demais, de um lado ao outro num passo");
        // Coming at the corner, it hits the wall it reaches last.
        hit(box.crossing(-10, 70, -20, 10, 70, 0), 2, 70, -8, Side.NORTH, "de quina, pelo norte");
        check(box.crossing(-20, 70, -10, -10, 70, 0) == null, "de quina, sem chegar");
        check(box.crossing(-20, 70, 0, 0, 70, -20) == null, "corta o canto por fora");
        check(box.crossing(10, 70, 10, 20, 70, 20) == null, "já estava dentro");
        check(box.crossing(10, 70, 10, -20, 70, 10) == null, "saindo");
        check(box.crossing(-9, 70, 10, -9, 70, 90) == null, "andando ao longo da parede");
        check(box.crossing(-9, 70, 10, -9, 70, 10) == null, "parado do lado de fora");

        hit(box.contact(-9, 70, 10, -9, 70, 10, 2), -8, 70, 10, Side.WEST, "encostando com o corpo largo");
        hit(box.contact(100, 70, 100, 100, 70, 100, 2), 100, 70, 100, Side.NONE, "nascido no meio");
        check(box.nearestWall(-20, 70, 400).side() != Side.NONE, "a quina tem dono");
        hit(box.nearestWall(100, 64, 330), 100, 64, 345, Side.SOUTH, "a parede mais próxima por dentro");

        shots(box);

        check(box.reachesChunk(0, 0, 24) && box.reachesChunk(8, 10, 24) && box.reachesChunk(-2, 0, 24), "pedaços vigiados");
        check(!box.reachesChunk(-5, 0, 24) && !box.reachesChunk(0, 24, 24), "pedaços longe demais");
        // Whoever comes from a chunk that is not watched still has a wall ahead when it enters one that is.
        for (int chunk = -40; chunk < 40; chunk++) {
            if (box.reachesChunk(chunk, 5, Barrier.BAND)) continue;
            check(!box.contains(chunk * 16, 80) && !box.contains(chunk * 16 + 15.99, 80), "ninguém entra sem passar por um pedaço vigiado");
        }
    }

    /** The way of a shot, tick by tick, from many places outside and at many speeds: it always goes out on the wall, never past it. */
    private static void shots(BarrierBox box) {
        check(box.pierced(100, 70, 350, 100, 70, 346) == null, "disparo ainda do lado de fora");
        hit(box.pierced(100, 70, 346, 100, 70, 343), 100, 70, 345, Side.SOUTH, "flecha a 3 blocos por tique");
        check(box.pierced(-9, 70, -7, -7, 70, -9) != null, "raspando a quina");
        hit(box.pierced(-10, 70, 341, 0, 70, 351), -8, 70, 343, Side.WEST, "entra e sai pelo canto no mesmo tique");
        hit(box.pierced(100, 70, 100, 103, 70, 100), 103, 70, 100, Side.NONE, "disparado de dentro");
        for (double speed : new double[] {0.2, 1.2, 3, 7.5, 60, 400}) {
            for (int angle = -80; angle <= 80; angle += 5) {
                for (double start = 0.01; start < 9; start += 0.37) {
                    double dx = Math.sin(Math.toRadians(angle)) * speed, dz = -Math.cos(Math.toRadians(angle)) * speed;
                    double x = 128, z = 345 + start;
                    Contact met = null;
                    for (int tick = 0; tick < 500 && met == null && x > -8 && x < 265; tick++) {
                        met = box.pierced(x, 70, z, x + dx, 70, z + dz);
                        check(met != null || !box.contains(x + dx, z + dz), "um disparo passou a " + speed + " por tique");
                        x += dx;
                        z += dz;
                    }
                    if (met != null) check(Math.abs(box.gap(met.x(), met.z())) < 1.0E-6 && met.side() != Side.NONE, "apagou fora da parede: " + met);
                    else check(x <= -8 || x >= 265, "o disparo sumiu do teste");
                }
            }
        }
    }

    private static void rule() {
        is(Verdict.HOSTILE, true, Trait.ENEMY, Trait.MONSTER);
        is(Verdict.HOSTILE, true, Trait.ENEMY);
        is(Verdict.HOSTILE, true, Trait.MONSTER);
        // An enderman is neutral and an enemy: it is a monster all the same.
        is(Verdict.HOSTILE, true, Trait.ENEMY, Trait.MONSTER, Trait.NEUTRAL);
        is(Verdict.HOSTILE, false, Trait.ENEMY, Trait.MONSTER);
        is(Verdict.LISTED, true, Trait.LISTED);
        is(Verdict.LISTED, false, Trait.LISTED, Trait.MONSTER, Trait.NEUTRAL);

        is(Verdict.PLAYER, true, Trait.PLAYER, Trait.LISTED, Trait.ENEMY);
        is(Verdict.OURS, true, Trait.OURS, Trait.LISTED, Trait.ENEMY, Trait.MONSTER);
        is(Verdict.OWNED, true, Trait.LISTED, Trait.OWNED);
        is(Verdict.OWNED, true, Trait.ENEMY, Trait.MONSTER, Trait.OWNED);
        is(Verdict.RIDDEN, true, Trait.LISTED, Trait.RIDDEN);

        // A goblin of Tensura: in the category of the monsters, but only fights back.
        is(Verdict.PEACEFUL, true, Trait.MONSTER, Trait.NEUTRAL);
        is(Verdict.ATTACKING, true, Trait.MONSTER, Trait.NEUTRAL, Trait.ATTACKING);
        is(Verdict.PEACEFUL, false, Trait.MONSTER, Trait.NEUTRAL, Trait.ATTACKING);
        is(Verdict.OWNED, true, Trait.MONSTER, Trait.NEUTRAL, Trait.ATTACKING, Trait.OWNED);
        is(Verdict.PEACEFUL, true);
        is(Verdict.ATTACKING, true, Trait.ATTACKING);
        is(Verdict.PEACEFUL, true, Trait.GUARDIAN, Trait.ATTACKING);

        for (Verdict verdict : Verdict.values()) check(!(verdict.malign && verdict.isGuest()) && !verdict.why.isBlank(), "veredito " + verdict);
    }

    private static void is(Verdict expected, boolean comingIn, Trait... traits) {
        Set<Trait> all = EnumSet.noneOf(Trait.class);
        all.addAll(Set.of(traits));
        Verdict got = MalignRule.judge(new Someone(all), comingIn);
        check(got == expected, all + (comingIn ? " entrando" : " dentro") + ": esperava " + expected + ", deu " + got);
    }

    private static void hit(Contact got, double x, double y, double z, Side side, String what) {
        check(got != null && near(got.x(), x) && near(got.y(), y) && near(got.z(), z) && got.side() == side, what + ": " + got);
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1.0E-6;
    }

    private static void check(boolean right, String what) {
        checks++;
        if (!right) throw new AssertionError(what);
    }
}
