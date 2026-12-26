package io.github.felipebfranco.soberania.bridge.shadow;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/** Who answers for whom: an arrow for the archer, the archer for the one who summoned it, and so on. */
final class Bonds {
    /** Helpers of helpers of helpers. More than this is a circle, or somebody else's problem. */
    static final int DEPTH = 6;

    private Bonds() {}

    /** The one it starts from and everyone above it, nearest first. */
    static <T> Set<T> chain(T from, Function<T, ? extends Collection<T>> above) {
        Set<T> all = new LinkedHashSet<>();
        all.add(from);
        List<T> level = List.of(from);
        for (int i = 0; i < DEPTH && !level.isEmpty(); i++) {
            level = level.stream().flatMap(one -> above.apply(one).stream()).filter(all::add).toList();
        }
        return all;
    }

    static <T> boolean reaches(T from, Function<T, ? extends Collection<T>> above, Predicate<T> goal) {
        // Most of them answer for themselves.
        return goal.test(from) || chain(from, above).stream().anyMatch(goal);
    }
}
