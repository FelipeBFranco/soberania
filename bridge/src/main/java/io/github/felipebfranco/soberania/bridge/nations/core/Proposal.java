package io.github.felipebfranco.soberania.bridge.nations.core;

/**
 * What an envoy brings to a colony.
 *
 * @param nation who sends it
 * @param colony the colony, as a nation id
 * @param amount silver coins asked, when it asks for any
 * @param day    the day it was sent
 */
public record Proposal(Kind kind, int nation, int colony, int amount, int day) {
    public enum Kind { TRADE, ALLIANCE, TRIBUTE, PEACE }

    /** The envoy waits this many days for an answer. */
    public static final int PATIENCE = 3;
}
