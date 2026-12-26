package io.github.felipebfranco.soberania.bridge.nations.core;

import java.util.List;
import java.util.Map;

/**
 * What nations of the same people share. Comes from a file, so that the lore can change without touching code.
 *
 * @param formal     the whole name, "Concílio de Velaris"; the short one is for the news
 * @param aggression how quick they are to threaten and fight, 0 to 1
 * @param commerce   how much they like trade, 0 to 1
 * @param honor      how much they keep their word, 0 to 1
 * @param goods      item id to the price of 64 of it, in the capital's bronze coins
 * @param raiders    which of MineColonies' raiders march under their banner
 */
public record Culture(String id, String formal, String people, double aggression, double commerce, double honor, String raiders, int color,
                      List<String> nations, List<String> houses, List<String> rulers, List<Coin> coins, Map<String, Integer> goods) {
    public record Coin(String singular, String plural) {}
}
