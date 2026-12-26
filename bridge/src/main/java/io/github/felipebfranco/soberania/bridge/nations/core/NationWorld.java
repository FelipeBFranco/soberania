package io.github.felipebfranco.soberania.bridge.nations.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The kingdoms of the world and one day of their lives. Plain Java on purpose: no game class is used here,
 * so a thousand days can be checked in a second without opening the game.
 */
public final class NationWorld {
    public static final int LAND_PER_NATION = 10;
    private static final int LEAST_LAND = 4;
    private static final int MOST_WARS = 2;
    private static final int TRUCE_DAYS = 50;
    private static final int LONGEST_WAR = 30;
    /** Below this stability the house falls. */
    private static final int FALL = 15;
    /** How many times its first land a nation holds before the edges start to slip away. */
    private static final double TOO_WIDE = 1.3;
    /** A pact lasts at least this long before cooling down. */
    private static final int SETTLE_DAYS = 12;
    private static final int CHRONICLE_SIZE = 200;

    public final Map<Integer, Nation> nations = new LinkedHashMap<>();
    public final Map<Long, Relation> relations = new LinkedHashMap<>();
    public final List<News> chronicle = new ArrayList<>();
    public long seed;
    public int day;
    public int nextId = 1;

    private Map<String, Culture> cultures = Map.of();
    private List<WorldEvent> events = List.of();

    public void rules(Map<String, Culture> cultures, List<WorldEvent> events) {
        this.cultures = cultures;
        this.events = events;
    }

    /** Fills an empty world. The same seed always gives the same kingdoms. */
    public void populate(long seed, int count, int centerX, int centerZ) {
        this.seed = seed;
        Random random = new Random(seed);
        List<Culture> choices = new ArrayList<>(cultures.values());
        choices.sort(Comparator.comparing(Culture::id));
        if (choices.isEmpty()) return;
        java.util.Collections.shuffle(choices, random);
        // Never two nations with one name: few names in the files mean few nations in the world.
        count = Math.min(count, (int) choices.stream().flatMap(c -> c.nations().stream()).distinct().count());
        double turn = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            Culture culture = choices.get(i % choices.size());
            Nation nation = new Nation(nextId++, culture.id(), 0);
            nation.name = unused(culture.nations(), random, n -> n.name);
            crown(nation, culture, random);
            int coin = random.nextInt(culture.coins().size());
            nation.coin = culture.coins().get(coin).singular();
            nation.coins = culture.coins().get(coin).plural();
            nation.makes = pick(names(culture.goods()), random);
            nation.needs = pick(otherGoods(culture), random);
            nation.color = culture.color();
            double angle = turn + Math.PI * 2 * i / count + random.nextDouble() * 0.5;
            double distance = 1800 + random.nextDouble() * 3200;
            nation.x = centerX + (int) (Math.cos(angle) * distance);
            nation.z = centerZ + (int) (Math.sin(angle) * distance);
            nation.aggression = around(culture.aggression(), random);
            nation.commerce = around(culture.commerce(), random);
            nation.honor = around(culture.honor(), random);
            nation.land = LAND_PER_NATION;
            nation.population = 120 + random.nextInt(200);
            nation.food = nation.population * 6;
            nation.army = nation.population * (0.06 + nation.aggression * 0.08);
            nation.treasury = nation.population * (1 + nation.commerce * 2);
            nation.stability = 50 + random.nextInt(30);
            nations.put(nation.id, nation);
        }
        for (Nation a : nations.values()) {
            for (Nation b : nations.values()) {
                if (a.id < b.id) between(a, b).remember("vizinhança antiga", random.nextInt(41) - 20, 60);
            }
        }
    }

    // One day.

    /** Lives one day and returns what happened, in order. */
    public List<News> step() {
        day++;
        // Seeded by the day: reloading a save cannot change what tomorrow brings.
        Random random = new Random(seed * 31 + day * 7919L);
        List<News> today = new ArrayList<>();
        List<Nation> own = nations.values().stream().filter(n -> !n.isPlayer()).toList();
        for (Nation nation : own) economy(nation, random);
        for (Nation nation : own) maybeEvent(nation, random, today);
        for (Nation nation : own) secede(nation, random, today);
        for (Nation nation : own) if (nation.stability <= FALL) fall(nation, random, today);
        for (int i = 0; i < own.size(); i++) {
            for (int j = i + 1; j < own.size(); j++) pair(own.get(i), own.get(j), random, today);
        }
        for (Relation relation : relations.values()) relation.forget(day);
        chronicle.addAll(today);
        if (chronicle.size() > CHRONICLE_SIZE) chronicle.subList(0, chronicle.size() - CHRONICLE_SIZE).clear();
        return today;
    }

    private void economy(Nation nation, Random random) {
        double room = nation.land * 55.0;
        double harvest = 0.85 + random.nextDouble() * 0.35;
        nation.food += Math.min(nation.population, room) * harvest - nation.population * 0.95;
        nation.food = Math.min(nation.food, nation.population * 20);
        if (nation.food < 0) {
            nation.food = 0;
            nation.population *= 0.985;
            nation.stability -= 2;
        } else {
            nation.population += nation.population * 0.012 * (1 - nation.population / room);
        }
        nation.population = Math.max(30, nation.population);

        long partners = relationsOf(nation).stream().filter(r -> r.state == Relation.State.TRADE || r.state == Relation.State.ALLIANCE).count();
        nation.treasury += nation.population * (0.02 + 0.006 * partners * (0.5 + nation.commerce)) - nation.army * 0.12;
        nation.treasury = Math.min(nation.treasury, nation.population * 12);
        if (nation.treasury < 0) {
            nation.treasury = 0;
            nation.army *= 0.95;
            nation.stability -= 1;
        }
        double wanted = nation.population * (0.05 + nation.aggression * 0.08) * (isAtWar(nation) ? 1.6 : 1);
        nation.army += (wanted - nation.army) * 0.04;
        double calm = isAtWar(nation) ? 45 : 68;
        nation.stability += (calm - nation.stability) * 0.03;
        nation.stability = Math.min(100, nation.stability);
    }

    private void maybeEvent(Nation nation, Random random, List<News> today) {
        if (events.isEmpty() || random.nextDouble() > 0.12) return;
        int total = events.stream().mapToInt(WorldEvent::weight).sum();
        int at = random.nextInt(total);
        for (WorldEvent event : events) {
            at -= event.weight();
            if (at >= 0) continue;
            nation.population *= 1 + event.population();
            nation.food *= 1 + event.food();
            nation.treasury *= 1 + event.treasury();
            nation.army *= 1 + event.army();
            nation.stability = Math.min(100, nation.stability + event.stability());
            today.add(new News(day, 1, fill(event.text(), nation)));
            return;
        }
    }

    /** A kingdom never disappears: its house does, and the next one starts again with the same land. */
    private void fall(Nation nation, Random random, List<News> today) {
        String old = nation.house;
        Culture culture = cultures.get(nation.culture);
        if (culture != null) crown(nation, culture, random);
        nation.stability = 45;
        nation.army *= 0.6;
        nation.treasury *= 0.5;
        nation.lastFall = day;
        for (Nation other : nations.values()) {
            if (other == nation) continue;
            Relation relation = between(nation, other);
            relation.memories.clear();
            if (relation.state == Relation.State.WAR) truce(relation);
        }
        today.add(new News(day, 3, Words.the(old) + " caiu em " + nation.name + ". Quem governa agora é " + nation.ruler + ", " + Words.of(nation.house) + "."));
    }

    /** What is far from the throne obeys less: a nation that grows too much loses its edges to the smallest one. */
    private void secede(Nation nation, Random random, List<News> today) {
        double wide = (double) nation.land / LAND_PER_NATION - TOO_WIDE;
        if (wide <= 0 || random.nextDouble() > wide * 0.12) return;
        Nation smallest = nations.values().stream().filter(n -> !n.isPlayer() && n != nation).min(Comparator.comparingInt(n -> n.land)).orElse(null);
        if (smallest == null) return;
        nation.land--;
        smallest.land++;
        nation.stability -= 4;
        between(nation, smallest).remember("a província rebelde", -12, day + 30);
        today.add(new News(day, 2, "Uma província longe do trono de " + nation.name + " trocou de bandeira e agora é de " + smallest.name + "."));
    }

    // Diplomacy.

    private void pair(Nation a, Nation b, Random random, List<News> today) {
        Relation relation = between(a, b);
        if (relation.state == Relation.State.WAR) {
            war(a, b, relation, random, today);
            return;
        }
        if (relation.state == Relation.State.TRUCE) {
            if (day < relation.until) return;
            relation.become(Relation.State.NEUTRAL, day);
        }
        drift(a, b, relation, random);
        int opinion = relation.opinion();
        switch (relation.state) {
            case NEUTRAL -> {
                if (opinion >= 15 && random.nextDouble() < 0.05 * (a.commerce + b.commerce)) {
                    relation.become(Relation.State.TRADE, day);
                    today.add(new News(day, 2, a.name + " e " + b.name + " abriram comércio."));
                }
            }
            case TRADE -> {
                if (opinion < -5 && day - relation.since >= SETTLE_DAYS) {
                    relation.become(Relation.State.NEUTRAL, day);
                    today.add(new News(day, 2, b.name + " fechou a fronteira para os mercadores de " + a.name + "."));
                } else if (opinion >= 45 && day - relation.since >= SETTLE_DAYS && random.nextDouble() < 0.04) {
                    relation.become(Relation.State.ALLIANCE, day);
                    today.add(new News(day, 3, a.name + " e " + b.name + " juraram aliança."));
                }
            }
            case ALLIANCE -> {
                if (opinion < 15 && day - relation.since >= SETTLE_DAYS) {
                    relation.become(Relation.State.TRADE, day);
                    today.add(new News(day, 2, "A aliança entre " + a.name + " e " + b.name + " acabou sem briga e sem festa."));
                }
            }
            default -> { }
        }
        if (relation.state != Relation.State.ALLIANCE && opinion <= -30) maybeWar(a, b, relation, random, today);
    }

    /** Small daily reasons to like or dislike each other. */
    private void drift(Nation a, Nation b, Relation relation, Random random) {
        if (relation.state == Relation.State.TRADE || relation.state == Relation.State.ALLIANCE) relation.remember("bons negócios", 22, day + 20);
        if (a.culture.equals(b.culture)) relation.remember("mesmo povo", 12, day + 20);
        Nation biggest = biggest();
        if (biggest != null && biggest.land > LAND_PER_NATION * 1.5) {
            // Everyone fears the one that grows too much, and the others draw together.
            if (a == biggest || b == biggest) relation.remember("medo de quem cresce demais", -25, day + 10);
            else relation.remember("inimigo em comum", 20, day + 10);
        }
        double chance = random.nextDouble();
        double anger = (a.aggression + b.aggression) / 2;
        if (chance < 0.025 * (0.4 + anger * 2)) relation.remember("disputa de fronteira", -18 - random.nextInt(20), day + 40);
        else if (chance > 0.985) relation.remember("casamento entre as casas", 25, day + 80);
        else if (chance > 0.96) relation.remember("presentes trocados", 14, day + 30);
    }

    private void maybeWar(Nation a, Nation b, Relation relation, Random random, List<News> today) {
        if (wars() >= MOST_WARS || isAtWar(a) || isAtWar(b)) return;
        Nation attacker = a.aggression * a.strength() >= b.aggression * b.strength() ? a : b;
        Nation target = attacker == a ? b : a;
        if (attacker.strength() < target.strength() * 0.8 || attacker.stability < 35) return;
        if (random.nextDouble() > 0.03 + attacker.aggression * 0.08) return;
        relation.become(Relation.State.WAR, day);
        relation.aggressor = attacker.id;
        today.add(new News(day, 3, attacker.name + " declarou guerra a " + target.name + "."));
        for (Nation ally : nations.values()) {
            if (ally.isPlayer() || ally == attacker || ally == target) continue;
            if (between(ally, target).state == Relation.State.ALLIANCE) {
                between(ally, attacker).remember("atacou nosso aliado", -30, day + 60);
                ally.army *= 0.95;
                target.army += ally.army * 0.15;
            }
        }
    }

    private void war(Nation a, Nation b, Relation relation, Random random, List<News> today) {
        int length = day - relation.since;
        if (length > 0 && length % 5 == 0) {
            double powerA = a.strength() * (0.75 + random.nextDouble() * 0.5);
            double powerB = b.strength() * (0.75 + random.nextDouble() * 0.5);
            // Fighting at home helps.
            if (relation.aggressor == a.id) powerB *= 1.2;
            else powerA *= 1.2;
            Nation winner = powerA >= powerB ? a : b;
            Nation loser = winner == a ? b : a;
            double edge = Math.min(3, Math.max(powerA, powerB) / Math.max(1, Math.min(powerA, powerB)));
            relation.score += (winner == a ? 1 : -1) * (6 + edge * 4);
            winner.army *= 0.95;
            loser.army *= 0.87;
            loser.stability -= 13;
            winner.stability -= 2;
            today.add(new News(day, 2, winner.name + " venceu " + loser.name + " em batalha. " + reason(edge)));
        }
        if (Math.abs(relation.score) >= 28 || length >= LONGEST_WAR) peace(a, b, relation, today);
    }

    private static String reason(double edge) {
        return edge > 1.8 ? "Foi número contra coragem, e venceu o número." : edge > 1.25 ? "A tropa mais descansada levou a melhor." : "Por muito pouco.";
    }

    private void peace(Nation a, Nation b, Relation relation, List<News> today) {
        Nation winner = relation.score >= 0 ? a : b;
        Nation loser = winner == a ? b : a;
        boolean clear = Math.abs(relation.score) >= 14;
        String text;
        if (clear) {
            double tribute = loser.treasury * 0.25;
            loser.treasury -= tribute;
            winner.treasury += tribute;
            boolean land = loser.land > LEAST_LAND;
            if (land) {
                loser.land--;
                winner.land++;
            }
            text = loser.name + " pediu paz a " + winner.name + (land ? ". Entregou ouro e uma faixa de terra." : ". Entregou o ouro que tinha.");
        } else {
            text = a.name + " e " + b.name + " assinaram paz. Ninguém ganhou, e ninguém quis dizer isso em voz alta.";
        }
        truce(relation);
        relation.remember("a guerra passada", -15, day + 90);
        today.add(new News(day, 3, text));
    }

    private void truce(Relation relation) {
        relation.become(Relation.State.TRUCE, day);
        relation.until = day + TRUCE_DAYS;
    }

    // Looking things up.

    public Relation between(Nation a, Nation b) {
        return relations.computeIfAbsent(key(a.id, b.id), k -> new Relation());
    }

    public static long key(int a, int b) {
        return (long) Math.min(a, b) << 32 | Math.max(a, b);
    }

    public Collection<Relation> relationsOf(Nation nation) {
        List<Relation> found = new ArrayList<>();
        relations.forEach((key, relation) -> {
            if ((int) (key >> 32) == nation.id || (int) (long) key == nation.id) found.add(relation);
        });
        return found;
    }

    public boolean isAtWar(Nation nation) {
        return relationsOf(nation).stream().anyMatch(r -> r.state == Relation.State.WAR);
    }

    public int wars() {
        return (int) relations.values().stream().filter(r -> r.state == Relation.State.WAR).count();
    }

    private Nation biggest() {
        return nations.values().stream().filter(n -> !n.isPlayer()).max(Comparator.comparingInt(n -> n.land)).orElse(null);
    }

    public Nation ofColony(int colony) {
        return nations.values().stream().filter(n -> n.colony == colony && colony != 0).findFirst().orElse(null);
    }

    public Nation addColony(int colony, String name, int x, int z) {
        Nation nation = new Nation(nextId++, "", colony);
        nation.name = name;
        nation.house = "";
        nation.ruler = "";
        nation.x = x;
        nation.z = z;
        nation.stability = 70;
        nation.color = 0xD4AF37;
        nations.put(nation.id, nation);
        return nation;
    }

    public void remove(Nation nation) {
        nations.remove(nation.id);
        relations.keySet().removeIf(key -> (int) (key >> 32) == nation.id || (int) (long) key == nation.id);
    }

    /** Nations of peoples that no longer exist in the files. */
    public List<Nation> strays() {
        return nations.values().stream().filter(n -> !n.isPlayer() && !cultures.containsKey(n.culture)).toList();
    }

    // Names.

    private void crown(Nation nation, Culture culture, Random random) {
        nation.house = unused(culture.houses(), random, n -> n.house);
        nation.ruler = unused(culture.rulers(), random, n -> n.ruler);
    }

    private String unused(List<String> names, Random random, java.util.function.Function<Nation, String> taken) {
        List<String> free = names.stream().filter(name -> nations.values().stream().noneMatch(n -> name.equals(taken.apply(n)))).toList();
        return pick(free.isEmpty() ? names : free, random);
    }

    private List<String> otherGoods(Culture culture) {
        List<String> goods = cultures.values().stream().sorted(Comparator.comparing(Culture::id)).flatMap(c -> names(c.goods()).stream())
            .filter(g -> !culture.goods().containsKey(g)).distinct().toList();
        return goods.isEmpty() ? names(culture.goods()) : goods;
    }

    /** In a fixed order, so that the same seed always picks the same thing. */
    private static List<String> names(Map<String, Integer> goods) {
        return goods.keySet().stream().sorted().toList();
    }

    /** What one load of the item is worth, in the capital's bronze coins. */
    public int price(String item) {
        return cultures.values().stream().map(c -> c.goods().get(item)).filter(java.util.Objects::nonNull).findFirst().orElse(20);
    }

    /** What was lacking has just arrived: tomorrow it will be something else. */
    public void changeNeeds(Nation nation, Random random) {
        Culture culture = cultures.get(nation.culture);
        if (culture == null) return;
        List<String> goods = otherGoods(culture).stream().filter(g -> !g.equals(nation.needs)).toList();
        if (!goods.isEmpty()) nation.needs = pick(goods, random);
    }

    private static String pick(List<String> from, Random random) {
        return from.get(random.nextInt(from.size()));
    }

    private static double around(double value, Random random) {
        return Math.max(0.05, Math.min(0.95, value + (random.nextDouble() - 0.5) * 0.3));
    }

    private static String fill(String text, Nation nation) {
        return text.replace("{nation}", nation.name).replace("{ruler}", nation.ruler).replace("{house}", nation.house);
    }
}
