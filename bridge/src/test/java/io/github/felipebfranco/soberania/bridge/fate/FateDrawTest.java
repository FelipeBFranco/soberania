package io.github.felipebfranco.soberania.bridge.fate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** The tome never gives what is barred, owned or switched off, and everything else comes out with the same chance. No game running. */
public final class FateDrawTest {
    private static int checks;

    public static void main(String[] args) {
        List<String> pool = List.of("a:one", "a:two", "a:three", "a:tamer", "a:owned", "a:off");
        Set<String> refused = Set.of("a:owned", "a:off");
        List<String> left = FateDraw.candidates(pool, List.of("b:extra", "a:one"), List.of("a:tamer"), refused::contains);
        check(left.equals(List.of("a:one", "a:two", "a:three", "b:extra")), "barred, owned and switched off stay out; extras come in once: " + left);
        check(FateDraw.candidates(pool, List.of("a:tamer"), List.of("a:tamer"), refused::contains).equals(List.of("a:one", "a:two", "a:three")), "barred wins over extras");
        check(FateDraw.candidates(pool, List.of(), pool, id -> false).isEmpty(), "nothing left");
        check(FateDraw.draw(List.of(), n -> 0) == null, "an empty draw gives nothing");

        Random random = new Random(7);
        Map<String, Integer> times = new HashMap<>();
        for (int i = 0; i < 40000; i++) times.merge(FateDraw.draw(left, random::nextInt), 1, Integer::sum);
        check(times.keySet().equals(Set.copyOf(left)), "all of them come up");
        for (int count : times.values()) check(count > 9500 && count < 10500, "same chance for each: " + times);
        System.out.println("FateDrawTest: " + checks + " checks");
    }

    private static void check(boolean right, String what) {
        checks++;
        if (!right) throw new AssertionError(what);
    }
}
