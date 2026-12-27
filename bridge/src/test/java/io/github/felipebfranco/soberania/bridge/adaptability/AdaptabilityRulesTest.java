package io.github.felipebfranco.soberania.bridge.adaptability;

import net.minecraft.nbt.CompoundTag;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Plain checks, no test library: runs with {@code gradlew check}. */
public final class AdaptabilityRulesTest {
    private static int checks;

    public static void main(String[] args) {
        parts();
        abilities();
        energy();
        limits();
        lessons();
        oldSaves();
        halfwayLessonsDoNotPileUp();
        places();
        System.out.println("AdaptabilityRules: " + checks + " verificações, todas certas.");
    }

    private static void parts() {
        near(0.75, AbsorbRules.fresh(false, 1, 0, true));
        near(1.25, AbsorbRules.fresh(true, 1, 0, true));
        near(0, AbsorbRules.fresh(false, 1, 0.75, true));
        near(0.5, AbsorbRules.fresh(true, 1, 0.75, true));
        near(0, AbsorbRules.fresh(false, 1, 1.25, true));
        near(0.075, AbsorbRules.fresh(false, 0.1, 0, true));
        near(0.675, AbsorbRules.fresh(false, 1, 0.075, true));
        near(0.75, AbsorbRules.fresh(false, 3, 0, true));
        near(0.75, AbsorbRules.fresh(false, 1, 0.75, false));
    }

    private static void abilities() {
        same(0, AbsorbRules.abilities(0, false));
        same(1, AbsorbRules.abilities(1, false));
        same(3, AbsorbRules.abilities(4, false));
        same(6, AbsorbRules.abilities(8, false));
        same(8, AbsorbRules.abilities(8, true));
        Random random = new Random(7);
        List<Integer> list = List.of(1, 2, 3, 4, 5, 6, 7, 8);
        for (int i = 0; i < 200; i++) {
            List<Integer> picked = AbsorbRules.pick(8, list, false, random::nextInt);
            same(6, picked.size());
            same(6, new HashSet<>(picked).size());
        }
        same(0, AbsorbRules.pick(8, List.of(7, 8), false, random::nextInt).size());
        same(2, AbsorbRules.pick(8, List.of(7, 8), true, random::nextInt).size());
        same(1, AbsorbRules.pick(8, List.of(6, 7, 8), false, random::nextInt).size());
    }

    private static void energy() {
        near(1, AbsorbRules.energyScale(400, 600, 1_000_000));
        near(0.5, AbsorbRules.energyScale(1_000_000, 1_000_000, 1_000_000));
        near(1, AbsorbRules.energyScale(0, 0, 1_000_000));
    }

    private static void limits() {
        check(AbsorbRules.limit(List.of(), "a:b") == Double.POSITIVE_INFINITY, "sem teto");
        near(2000, AbsorbRules.limit(List.of("a:c=1", "a:b = 2000"), "a:b"));
        check(AbsorbRules.limit(List.of("a:b=muito"), "a:b") == Double.POSITIVE_INFINITY, "ilegível não é teto");
        near(0, AbsorbRules.limit(List.of("a:b=-5"), "a:b"));
        near(300_000, AbsorbRules.past(300_000, 10_000));
        near(1_000_000, AbsorbRules.past(5_000_000, 10_000));
        near(20, AbsorbRules.past(5, 20));
    }

    private static void lessons() {
        CompoundTag root = new CompoundTag();
        same(1, Lessons.learn(root, "ataques", "x", 1, 20, 100));
        same(0, Lessons.learn(root, "ataques", "x", 1, 20, 119));
        same(2, Lessons.learn(root, "ataques", "x", 1, 20, 120));
        same(4, Lessons.learn(root, "ataques", "x", 2, 20, 200));
        same(0, Lessons.learn(root, "ataques", "x", 1, 20, 900));
        check(Lessons.knows(root, "ataques", "x"), "aprendido");
        check(!Lessons.knows(root, "inimigos", "x"), "cada livro é um");
        // The clock of the world can be set back.
        same(1, Lessons.learn(root, "ataques", "y", 1, 20, 5000));
        same(2, Lessons.learn(root, "ataques", "y", 1, 20, 10));
    }

    private static void oldSaves() {
        CompoundTag page = new CompoundTag();
        page.putInt("giros", 4);
        page.putLong("quando", 12);
        CompoundTag half = new CompoundTag();
        half.putInt("giros", 3);
        half.putLong("quando", 12);
        CompoundTag book = new CompoundTag();
        book.put("velho", page);
        book.put("meio", half);
        CompoundTag root = new CompoundTag();
        root.put("ataques", book);
        check(Lessons.knows(root, "ataques", "velho"), "o prazo antigo não vale mais");
        same(4, Lessons.learn(root, "ataques", "meio", 1, 20, 9_000_000));
        for (int i = 0; i < 40; i++) for (int turn = 0; turn < 4; turn++) Lessons.learn(root, "ataques", "novo" + i, 1, 20, 10_000_000 + i * 100 + turn * 20);
        check(Lessons.knows(root, "ataques", "velho") && Lessons.knows(root, "ataques", "novo0"), "aprender outros não empurra o que já se sabe");
    }

    private static void halfwayLessonsDoNotPileUp() {
        CompoundTag root = new CompoundTag();
        Lessons.learn(root, "ataques", "sabido", 4, 0, 1);
        for (int i = 0; i < 2000; i++) Lessons.learn(root, "ataques", "jogador" + i, 1, 20, 10 + i);
        CompoundTag book = root.getCompound("ataques");
        same(Lessons.HALFWAY_KEPT + 1, book.size());
        check(Lessons.knows(root, "ataques", "sabido"), "o completo fica");
        same(1, Lessons.turns(root, "ataques", "jogador1999"));
        same(0, Lessons.turns(root, "ataques", "jogador0"));
    }

    private static void places() {
        Set<String> keys = new HashSet<>();
        for (Place place : Place.values()) {
            check(keys.add(place.key()), "chaves diferentes");
            check(Place.of(place.key()) == place, "volta pela chave");
        }
        check(Place.of("minecraft:mob_attack") == null, "golpe não é ambiente");
    }

    private static void same(int expected, int got) {
        check(expected == got, "esperava " + expected + ", veio " + got);
    }

    private static void near(double expected, double got) {
        check(Math.abs(expected - got) < 1e-9, "esperava " + expected + ", veio " + got);
    }

    private static void check(boolean right, String what) {
        checks++;
        if (!right) throw new AssertionError(what);
    }
}
