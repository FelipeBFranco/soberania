package io.github.felipebfranco.soberania.bridge.shadow;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

/** Whom one legion is fighting. Nobody else may be hurt, and everybody is forgotten after a while of peace. */
final class FoeBook<T> {
    static final int MEMORY = 30 * ShadowRules.TICKS;
    static final int MOST = 32;

    /** The friend is the one it hurt, when it only did harm to somebody of the bearer's group. */
    private record Foe<T>(T who, int until, @Nullable UUID friend) {}

    private final Map<UUID, Foe<T>> foes = new HashMap<>();

    /** Says whether this one is new, or was only a friend's until now. When it is full, only who is already in it stays, and the friends' give way. */
    boolean mark(UUID id, T who, int now) {
        if (foes.size() >= MOST && !foes.containsKey(id) && !makeRoom()) return false;
        Foe<T> before = foes.put(id, new Foe<>(who, now + MEMORY, null));
        return before == null || before.friend() != null;
    }

    /** The same for who hurt a friend. It never takes the place of a foe of the bearer's own. */
    boolean markFor(UUID friend, UUID id, T who, int now) {
        Foe<T> before = foes.get(id);
        if (before == null ? foes.size() >= MOST : before.friend() == null) return false;
        foes.put(id, new Foe<>(who, now + MEMORY, friend));
        return before == null;
    }

    /** The fight goes on, for the same reason as before. */
    void renew(UUID id, int now) {
        foes.computeIfPresent(id, (same, foe) -> new Foe<>(foe.who(), now + MEMORY, foe.friend()));
    }

    private boolean makeRoom() {
        UUID least = null;
        int soonest = Integer.MAX_VALUE;
        for (Map.Entry<UUID, Foe<T>> entry : foes.entrySet()) {
            if (entry.getValue().friend() == null || entry.getValue().until() >= soonest) continue;
            least = entry.getKey();
            soonest = entry.getValue().until();
        }
        return least != null && foes.remove(least) != null;
    }

    boolean has(UUID id) {
        return foes.containsKey(id);
    }

    /** Drops the ones that are over: too long ago, or no longer a foe for the reason given. */
    void forget(int now, Predicate<T> over) {
        foes.values().removeIf(foe -> now > foe.until() || over.test(foe.who()));
    }

    /** Nobody fights for who is not a friend anymore. */
    void leave(Predicate<UUID> stranger) {
        foes.values().removeIf(foe -> foe.friend() != null && stranger.test(foe.friend()));
    }

    /** The friend it is a foe for, or null when it is one of the bearer's own. */
    @Nullable
    UUID friendOf(UUID id) {
        Foe<T> foe = foes.get(id);
        return foe == null ? null : foe.friend();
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
