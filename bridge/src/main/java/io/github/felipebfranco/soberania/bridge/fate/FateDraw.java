package io.github.felipebfranco.soberania.bridge.fate;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;

/** Which unique skills a tome may still give. Only ids, so it can be checked without a game. */
final class FateDraw {
    private FateDraw() {}

    /**
     * @param pool    what the pack lets a newborn receive
     * @param extras  what the settings add to it
     * @param barred  what the settings keep out, and what another mod already turned down with this same tome
     * @param refused what this player cannot receive: already has it, it is switched off, or it belongs to someone else
     */
    static List<String> candidates(Collection<String> pool, Collection<String> extras, Collection<String> barred, Predicate<String> refused) {
        Set<String> all = new LinkedHashSet<>(pool);
        all.addAll(extras);
        List<String> left = new ArrayList<>();
        for (String id : all) if (!barred.contains(id) && !refused.test(id)) left.add(id);
        return left;
    }

    /** One of them, all with the same chance; null when nothing is left. */
    static String draw(List<String> candidates, IntUnaryOperator random) {
        return candidates.isEmpty() ? null : candidates.get(random.applyAsInt(candidates.size()));
    }
}
