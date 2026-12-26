package io.github.felipebfranco.soberania.bridge.nations.core;

/** A nation marches on a colony tonight. Strength multiplies the usual size of a raid. */
public record Raid(int nation, int colony, double strength) {}
