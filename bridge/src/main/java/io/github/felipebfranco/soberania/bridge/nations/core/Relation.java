package io.github.felipebfranco.soberania.bridge.nations.core;

import java.util.ArrayList;
import java.util.List;

/** How two nations stand. Opinion is mutual and comes from what each remembers of the other. */
public final class Relation {
    public enum State { NEUTRAL, TRADE, ALLIANCE, WAR, TRUCE,
        /** Only between a colony and the kingdom it swore to. */
        VASSALAGE }

    /** A reason with a date to be forgotten, so that every decision can be explained. */
    public record Memory(String reason, int value, int until) {}

    public State state = State.NEUTRAL;
    public int since;
    /** Last day of a truce. */
    public int until;
    /** While at war: how much the lower id is winning by. */
    public double score;
    /** Who started the war. */
    public int aggressor;
    public final List<Memory> memories = new ArrayList<>();

    public int opinion() {
        int sum = 0;
        for (Memory memory : memories) sum += memory.value();
        return Math.max(-100, Math.min(100, sum));
    }

    public void remember(String reason, int value, int until) {
        // The same reason again renews the memory instead of piling up.
        memories.removeIf(m -> m.reason().equals(reason));
        memories.add(new Memory(reason, value, until));
    }

    void forget(int day) {
        memories.removeIf(m -> m.until() < day);
    }

    public void become(State state, int day) {
        this.state = state;
        since = day;
        score = 0;
    }
}
