package io.github.felipebfranco.soberania.bridge.shadow;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/** Whom one legion is fighting. Nobody else may be hurt, and everybody is forgotten after a while of peace. */
final class FoeBook<T> {
    static final int MEMORY = 30 * ShadowRules.TICKS;
    static final int MOST = 32;

    private record Foe<T>(T who, int until) {}

    private final Map<UUID, Foe<T>> foes = new HashMap<>();

    /** Says whether this one is new. When it is full, only who is already in it stays. */
    boolean mark(UUID id, T who, int now) {
        if (foes.size() >= MOST && !foes.containsKey(id)) return false;
        return foes.put(id, new Foe<>(who, now + MEMORY)) == null;
    }

    boolean has(UUID id) {
        return foes.containsKey(id);
    }

    /** Drops the ones that are over: too long ago, or no longer a foe for the reason given. */
    void forget(int now, Predicate<T> over) {
        foes.values().removeIf(foe -> now > foe.until() || over.test(foe.who()));
    }

    List<T> all() {
        Collection<Foe<T>> known = foes.values();
        return known.stream().map(Foe::who).toList();
    }

    int size() {
        return foes.size();
    }

    void clear() {
        foes.clear();
    }
}
