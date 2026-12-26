package io.github.felipebfranco.soberania.bridge.nations.core;

/** Something that may happen to a nation on any day. Effects are fractions of what it has; stability and opinion are points. */
public record WorldEvent(String text, int weight, double population, double food, double treasury, double army, double stability) {}
