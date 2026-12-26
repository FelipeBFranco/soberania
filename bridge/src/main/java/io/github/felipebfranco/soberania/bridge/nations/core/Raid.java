package io.github.felipebfranco.soberania.bridge.nations.core;

/**
 * A nation lays siege to a colony.
 *
 * @param strength multiplies the usual size of a raid
 * @param day      when it arrives, at nightfall
 * @param tries    nights it already waited because the colony was in no state to be attacked
 */
public record Raid(int nation, int colony, double strength, int day, int tries) {}
