package io.github.felipebfranco.soberania.bridge.nations.core;

/** A line of the world's chronicle. Weight says how much it matters: 1 everyday, 2 notable, 3 everyone hears about it. */
public record News(int day, int weight, String text) {}
