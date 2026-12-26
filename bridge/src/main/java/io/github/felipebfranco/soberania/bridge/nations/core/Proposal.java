package io.github.felipebfranco.soberania.bridge.nations.core;

/**
 * What an envoy brings to a colony.
 *
 * @param nation who sends it
 * @param colony the colony, as a nation id
 * @param amount silver coins asked, when it asks for any
 * @param day    the day it was sent
 * @param haggled whether the price was already brought down
 */
public record Proposal(Kind kind, int nation, int colony, int amount, int day, boolean haggled) {
    public Proposal(Kind kind, int nation, int colony, int amount, int day) {
        this(kind, nation, colony, amount, day, false);
    }

    public enum Kind { TRADE, ALLIANCE, TRIBUTE, PEACE,
        /** Pay, kneel or be besieged when the envoy's patience ends. */
        ULTIMATUM }

    /** The envoy waits this many days for an answer. */
    public static final int PATIENCE = 3;
}
