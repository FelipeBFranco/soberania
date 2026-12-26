package io.github.felipebfranco.soberania.bridge.nations.core;

import java.util.List;
import java.util.Random;

/** A job a kingdom gives to one player: so many heads, for so many of its coins. */
public final class Contract {
    /** How many days there are to finish it. */
    public static final int DAYS = 5;

    /** Who troubles the roads, and how many of them make one day of work. */
    private record Prey(List<String> types, String name, int amount) {}

    private static final List<Prey> PREY = List.of(
        new Prey(List.of("minecraft:zombie", "minecraft:husk", "minecraft:drowned", "minecraft:zombie_villager"), "mortos-vivos", 14),
        new Prey(List.of("minecraft:skeleton", "minecraft:stray", "minecraft:bogged"), "esqueletos", 12),
        new Prey(List.of("minecraft:spider", "minecraft:cave_spider", "tensura:black_spider"), "aranhas", 10),
        new Prey(List.of("minecraft:pillager", "minecraft:vindicator", "minecraft:witch"), "saqueadores e bruxas", 6),
        new Prey(List.of("tensura:direwolf", "tensura:blade_tiger", "tensura:giant_bear"), "feras da floresta", 6),
        new Prey(List.of("minecraft:creeper"), "creepers", 8));

    public final int nation;
    public final int prey;
    public final int coins;
    public final int until;
    public int done;

    public Contract(int nation, int prey, int coins, int until) {
        this.nation = nation;
        this.prey = Math.floorMod(prey, PREY.size());
        this.coins = coins;
        this.until = until;
    }

    /** What the nation needs done today. The same answer all day long, for everyone. */
    public static Contract today(NationWorld world, Nation nation) {
        Random random = new Random(world.seed * 13 + world.day * 7841L + nation.id * 331L);
        double bronze = 45 + random.nextInt(30) + nation.stage() * 6;
        return new Contract(nation.id, random.nextInt(PREY.size()), Math.max(3, (int) Math.round(bronze / nation.coinValue())), world.day + DAYS);
    }

    public int amount() {
        return PREY.get(prey).amount;
    }

    public String target() {
        return PREY.get(prey).name;
    }

    public boolean isDone() {
        return done >= amount();
    }

    /** @return whether this head counted */
    public boolean count(String type) {
        if (isDone() || !PREY.get(prey).types.contains(type)) return false;
        done++;
        return true;
    }
}
