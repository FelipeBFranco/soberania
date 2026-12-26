package io.github.felipebfranco.soberania.bridge.nations.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * How the kingdoms deal with the players' colonies: envoys, treaties, raids and trade routes.
 * Runs once a day, after {@link NationWorld#step()}. Plain Java, like the rest of this package.
 */
public final class ColonyDiplomacy {
    /** Items in one load. */
    public static final int LOAD = 64;
    private static final int DAYS_BETWEEN_ENVOYS = 4;
    private static final int DAYS_BETWEEN_RAIDS = 14;
    private static final int PEACEFUL_START = 7;
    private static final int PEACE_DAYS = 30;
    /** Who is everyone's friend is nobody's. */
    private static final int MOST_ALLIES = 2;
    /** A vassal pays a small tribute, once in this many days. */
    private static final int DAYS_BETWEEN_TRIBUTES = 7;
    /** Peace bought by paying an ultimatum. */
    private static final int BOUGHT_DAYS = 14;
    /** An army does not camp forever at the gates of a colony it cannot attack. */
    private static final int SIEGE_PATIENCE = 4;
    /** What each friend takes from the strength of a siege. */
    private static final double HELP = 0.8;
    /** Blocks a caravan covers in a day. */
    private static final double DAILY_MARCH = 1800;
    /** The colony earns this much more than the market price when it sells what is lacking. */
    private static final double NEED_BONUS = 1.5;

    /** What the outside world has to do about today: only the game side can place an envoy or start a raid. */
    public record Day(List<Raid> raids, List<News> news) {}

    /** What each colony remembers about the calendar. */
    public static final class Agenda {
        public int founded;
        public int lastEnvoy = -1000;
        public int lastRaid = -1000;
        public int lastTribute = -1000;
    }

    public final Map<Integer, Proposal> proposals = new HashMap<>();
    public final Map<Integer, Agenda> agendas = new HashMap<>();
    /** The siege on its way to each colony. */
    public final Map<Integer, Raid> sieges = new HashMap<>();
    public final List<Route> routes = new ArrayList<>();
    public int nextRoute = 1;

    private final NationWorld world;

    public ColonyDiplomacy(NationWorld world) {
        this.world = world;
    }

    /** A new colony: the closest kingdom takes notice and sends someone the next day. */
    public void founded(Nation colony) {
        Agenda agenda = agenda(colony);
        agenda.founded = world.day;
        agenda.lastEnvoy = world.day - DAYS_BETWEEN_ENVOYS + 1;
    }

    public void forget(Nation colony) {
        proposals.remove(colony.id);
        sieges.remove(colony.id);
        agendas.remove(colony.id);
        routes.removeIf(route -> route.colony == colony.id);
    }

    /** A nation left the world: nobody waits for its envoys, armies or carts any more. */
    public void lose(Nation nation) {
        proposals.values().removeIf(proposal -> proposal.nation() == nation.id);
        sieges.values().removeIf(raid -> raid.nation() == nation.id);
        routes.removeIf(route -> route.nation == nation.id);
    }

    public Agenda agenda(Nation colony) {
        return agendas.computeIfAbsent(colony.id, id -> new Agenda());
    }

    /**
     * One day.
     *
     * @param awake colonies with someone of theirs in the game. The others are left in peace: nobody comes home to a decision made without them.
     */
    public Day step(Set<Integer> awake) {
        Random random = new Random(world.seed * 17 + world.day * 104729L);
        List<Raid> raids = new ArrayList<>();
        List<News> news = new ArrayList<>();
        for (Route route : routes) travel(route, random, news);
        routes.removeIf(route -> route.state == Route.State.PAID);
        List<Nation> own = world.nations.values().stream().filter(n -> !n.isPlayer()).toList();
        if (own.isEmpty()) return new Day(raids, news);
        for (Nation colony : world.nations.values()) {
            if (!colony.isPlayer()) continue;
            if (!awake.contains(colony.id)) {
                Proposal waiting = proposals.get(colony.id);
                if (waiting != null) proposals.put(colony.id, new Proposal(waiting.kind(), waiting.nation(), waiting.colony(), waiting.amount(), waiting.day() + 1, waiting.haggled()));
                Raid siege = sieges.get(colony.id);
                if (siege != null) sieges.put(colony.id, new Raid(siege.nation(), siege.colony(), siege.strength(), siege.day() + 1, siege.tries()));
                continue;
            }
            expire(colony, news);
            for (Nation nation : own) keepUp(colony, nation, own, news);
            if (!proposals.containsKey(colony.id)) collectTribute(colony, own);
            if (!proposals.containsKey(colony.id)) maybeUltimatum(colony, own, random, news);
            if (!proposals.containsKey(colony.id)) sendEnvoy(colony, own, random);
            Raid siege = sieges.get(colony.id);
            if (siege != null && !world.nations.containsKey(siege.nation())) sieges.remove(colony.id);
            else if (siege != null && world.day >= siege.day()) raids.add(sieges.remove(colony.id));
        }
        return new Day(raids, news);
    }

    /** Daily reasons: trade warms up, and dealing with the enemy does not go unnoticed. */
    private void keepUp(Nation colony, Nation nation, List<Nation> own, List<News> news) {
        Relation relation = world.between(colony, nation);
        relation.forget(world.day);
        if (relation.state == Relation.State.TRUCE && world.day >= relation.until) relation.become(Relation.State.NEUTRAL, world.day);
        for (Nation other : own) {
            if (other == nation) continue;
            Relation.State ours = world.between(colony, other).state;
            Relation theirs = world.between(nation, other);
            if ((ours == Relation.State.ALLIANCE || ours == Relation.State.VASSALAGE) && (theirs.state == Relation.State.WAR || theirs.opinion() <= -20)) {
                relation.remember("aliado do inimigo", -40, world.day + 12);
            } else if (ours == Relation.State.TRADE && theirs.state == Relation.State.WAR) {
                relation.remember("negocia com o inimigo", -20, world.day + 10);
            }
        }
        if (!hasTreaty(relation)) return;
        relation.remember("bons negócios", 15, world.day + 20);
        if (relation.opinion() < -20) {
            relation.become(Relation.State.NEUTRAL, world.day);
            news.add(new News(world.day, 3, nation.name + " rompeu o tratado com " + colony.name + ": " + worstReason(relation) + "."));
        }
    }

    private void expire(Nation colony, List<News> news) {
        Proposal proposal = proposals.get(colony.id);
        if (proposal == null) return;
        Nation nation = world.nations.get(proposal.nation());
        if (nation == null) {
            proposals.remove(colony.id);
        } else if (world.day - proposal.day() >= Proposal.PATIENCE) {
            proposals.remove(colony.id);
            if (proposal.kind() == Proposal.Kind.ULTIMATUM) {
                besiege(colony, nation, world.day);
                news.add(new News(world.day, 3, "O prazo de " + nation.name + " para " + colony.name + " acabou sem resposta."));
                return;
            }
            if (proposal.kind() == Proposal.Kind.TRIBUTE) refuseTribute(world.between(colony, nation));
            else world.between(colony, nation).remember("deixou o emissário esperando", -8, world.day + 20);
            news.add(new News(world.day, 2, "O emissário de " + nation.name + " cansou de esperar em " + colony.name + " e foi embora."));
        }
    }

    // Envoys.

    private void sendEnvoy(Nation colony, List<Nation> own, Random random) {
        Agenda agenda = agenda(colony);
        if (world.day - agenda.lastEnvoy < DAYS_BETWEEN_ENVOYS) return;
        List<Nation> closest = own.stream().sorted(Comparator.comparingDouble(n -> distance(colony, n))).toList();
        for (Nation nation : closest) {
            // The first visit always comes, and from the closest one; later on, each has its own mood.
            boolean first = agenda.lastEnvoy == agenda.founded - DAYS_BETWEEN_ENVOYS + 1;
            if (!first && random.nextDouble() > 0.35) continue;
            Proposal proposal = whatTheyWant(colony, nation, first, random);
            if (proposal == null) continue;
            proposals.put(colony.id, proposal);
            agenda.lastEnvoy = world.day;
            return;
        }
    }

    private Proposal whatTheyWant(Nation colony, Nation nation, boolean first, Random random) {
        Relation relation = world.between(colony, nation);
        int opinion = relation.opinion();
        boolean bold = random.nextDouble() < nation.aggression && nation.stage() > colony.stage();
        Proposal.Kind kind;
        if (relation.state == Relation.State.TRUCE || relation.state == Relation.State.ALLIANCE || relation.state == Relation.State.VASSALAGE) return null;
        if (opinion <= -30) kind = Proposal.Kind.PEACE;
        else if (relation.state == Relation.State.TRADE) {
            if (opinion < 30 || allies(colony) >= MOST_ALLIES || random.nextDouble() > nation.honor) return null;
            kind = Proposal.Kind.ALLIANCE;
        } else if (bold && !first) kind = Proposal.Kind.TRIBUTE;
        else if (opinion >= -10) kind = Proposal.Kind.TRADE;
        else return null;
        int amount = switch (kind) {
            case TRIBUTE -> 2 + colony.stage() * 3;
            case PEACE -> 4 + colony.stage() * 4;
            case ULTIMATUM -> 5 + colony.stage() * 5;
            default -> 0;
        };
        return new Proposal(kind, nation.id, colony.id, amount, world.day);
    }

    /** A vassal's dues. They stay low: the lord wants a friend at the border, not a ruin. */
    private void collectTribute(Nation colony, List<Nation> own) {
        Agenda agenda = agenda(colony);
        if (world.day - agenda.lastTribute < DAYS_BETWEEN_TRIBUTES) return;
        for (Nation nation : own) {
            if (world.between(colony, nation).state != Relation.State.VASSALAGE) continue;
            agenda.lastTribute = world.day;
            proposals.put(colony.id, new Proposal(Proposal.Kind.TRIBUTE, nation.id, colony.id, 1 + colony.stage(), world.day));
            return;
        }
    }

    /** The player's answer. The coins, if any, were already taken by the caller. Returns what the envoy says. */
    public String answer(Proposal proposal, boolean accepted) {
        proposals.remove(proposal.colony());
        Nation colony = world.nations.get(proposal.colony());
        Nation nation = world.nations.get(proposal.nation());
        if (colony == null || nation == null) return "Não há mais o que conversar.";
        Relation relation = world.between(colony, nation);
        int day = world.day;
        if (accepted) {
            switch (proposal.kind()) {
                case TRADE -> {
                    relation.become(Relation.State.TRADE, day);
                    relation.remember("tratado assinado", 15, day + 60);
                }
                case ALLIANCE -> {
                    relation.become(Relation.State.ALLIANCE, day);
                    relation.remember("juramento de aliança", 25, day + 120);
                }
                case TRIBUTE -> relation.remember("pagou o tributo", 12, day + 20);
                case ULTIMATUM -> {
                    relation.remember("cedeu ao ultimato", 10, day + 25);
                    relation.become(Relation.State.TRUCE, day);
                    relation.until = day + BOUGHT_DAYS;
                }
                case PEACE -> {
                    Raid siege = sieges.get(colony.id);
                    if (siege != null && siege.nation() == nation.id) sieges.remove(colony.id);
                    relation.memories.removeIf(memory -> memory.value() < 0);
                    relation.become(Relation.State.TRUCE, day);
                    relation.until = day + PEACE_DAYS;
                }
            }
            return switch (proposal.kind()) {
                case TRADE -> "Então está assinado. Fico por aqui para cuidar das cargas.";
                case ALLIANCE -> "Palavra dada é palavra cumprida. Quem marchar contra vocês vai encontrar menos coragem no caminho.";
                case TRIBUTE -> "Sábia decisão. " + nation.ruler + " vai lembrar disso, por algum tempo.";
                case PEACE -> "Trinta dias sem espada. Use bem.";
                case ULTIMATUM -> "Conferido. O exército volta para casa, e por duas semanas ninguém daqui ouve falar de nós.";
            };
        }
        switch (proposal.kind()) {
            case TRADE, ALLIANCE -> relation.remember("recusou o tratado", -4, day + 15);
            case TRIBUTE -> refuseTribute(relation);
            case PEACE -> relation.remember("recusou a paz", -15, day + 25);
            case ULTIMATUM -> besiege(colony, nation, day + 1);
        }
        return switch (proposal.kind()) {
            case TRADE, ALLIANCE -> "Uma pena. Se mudar de ideia, nós voltamos.";
            case TRIBUTE -> nation.ruler + " não vai gostar. Durma com a guarda acordada.";
            case PEACE -> "Então que fale o aço.";
            case ULTIMATUM -> "Coragem não falta. Amanhã, ao cair da noite, " + nation.name + " estará nos seus muros. " + help(colony);
        };
    }

    /** Asks for less. Works once per ultimatum, and only when they have a reason to hurry home. */
    public Proposal haggle(Proposal proposal) {
        Nation colony = world.nations.get(proposal.colony());
        Nation nation = world.nations.get(proposal.nation());
        if (colony == null || nation == null || proposal.haggled() || !world.isAtWar(nation) && allies(colony) == 0 && nation.honor < 0.6) return null;
        Proposal less = new Proposal(proposal.kind(), proposal.nation(), proposal.colony(), Math.max(1, proposal.amount() / 2), proposal.day(), true);
        proposals.put(colony.id, less);
        return less;
    }

    /** Kneels before the kingdom that sent the ultimatum: protection and trade, for a weekly tribute. */
    public String swear(Proposal proposal) {
        proposals.remove(proposal.colony());
        Nation colony = world.nations.get(proposal.colony());
        Nation nation = world.nations.get(proposal.nation());
        if (colony == null || nation == null) return "Não há mais o que conversar.";
        for (Nation other : world.nations.values()) {
            Relation old = world.between(colony, other);
            // Nobody serves two lords.
            if (other != nation && other != colony && old.state == Relation.State.VASSALAGE) endTreaty(colony, other);
        }
        Relation relation = world.between(colony, nation);
        relation.memories.removeIf(memory -> memory.value() < 0);
        relation.become(Relation.State.VASSALAGE, world.day);
        relation.remember("juramento de vassalagem", 20, world.day + 60);
        agenda(colony).lastTribute = world.day;
        return "Levante-se. De hoje em diante, quem marchar contra " + colony.name + " responde a " + nation.name + ". O tributo é semanal, e pequeno.";
    }

    private void refuseTribute(Relation relation) {
        if (relation.state == Relation.State.VASSALAGE) {
            relation.become(Relation.State.NEUTRAL, world.day);
            relation.remember("quebrou o juramento de vassalagem", -45, world.day + 40);
        } else relation.remember("recusou o tributo", -35, world.day + 30);
    }

    public void endTreaty(Nation colony, Nation nation) {
        Relation relation = world.between(colony, nation);
        relation.become(Relation.State.NEUTRAL, world.day);
        relation.remember("rompeu o tratado", (int) (-10 - 15 * nation.honor), world.day + 40);
    }

    public List<Nation> partners(Nation colony) {
        return world.nations.values().stream().filter(n -> !n.isPlayer() && hasTreaty(world.between(colony, n))).toList();
    }

    public static boolean hasTreaty(Relation relation) {
        return relation.state == Relation.State.TRADE || relation.state == Relation.State.ALLIANCE || relation.state == Relation.State.VASSALAGE;
    }

    private List<Nation> friends(Nation colony) {
        return world.nations.values().stream().filter(n -> !n.isPlayer() && (world.between(colony, n).state == Relation.State.ALLIANCE
            || world.between(colony, n).state == Relation.State.VASSALAGE)).toList();
    }

    private long allies(Nation colony) {
        return friends(colony).size();
    }

    /** Who stands by the colony, in words. */
    public String help(Nation colony) {
        List<Nation> friends = friends(colony);
        if (friends.isEmpty()) return "";
        return String.join(" e ", friends.stream().map(n -> n.name).toList()) + (friends.size() == 1 ? " promete" : " prometem") + " cortar o caminho de parte da tropa.";
    }

    // Raids.

    /** War never comes unannounced: first an envoy with a price and a deadline. */
    private void maybeUltimatum(Nation colony, List<Nation> own, Random random, List<News> news) {
        Agenda agenda = agenda(colony);
        if (world.day - agenda.founded < PEACEFUL_START || world.day - agenda.lastRaid < DAYS_BETWEEN_RAIDS || sieges.containsKey(colony.id)) return;
        for (Nation nation : own) {
            Relation relation = world.between(colony, nation);
            if (relation.opinion() > -30 || relation.state != Relation.State.NEUTRAL || random.nextDouble() > 0.2 + nation.aggression * 0.5) continue;
            agenda.lastRaid = world.day;
            agenda.lastEnvoy = world.day;
            proposals.put(colony.id, new Proposal(Proposal.Kind.ULTIMATUM, nation.id, colony.id, 5 + colony.stage() * 5, world.day));
            news.add(new News(world.day, 3, nation.name + " mandou um ultimato a " + colony.name + ". O prazo é de " + Proposal.PATIENCE + " dias. Motivo: " + worstReason(relation) + "."));
            return;
        }
    }

    private void besiege(Nation colony, Nation nation, int day) {
        double strength = (0.7 + nation.stage() * 0.12) * Math.pow(HELP, allies(colony));
        sieges.put(colony.id, new Raid(nation.id, colony.id, strength, day, 0));
        agenda(colony).lastRaid = world.day;
        // They came, they fought, they are even: a grudge does not feed itself forever.
        world.between(colony, nation).remember("a noite do cerco", 12, world.day + 25);
    }

    /** The colony could not be attacked tonight. Returns false when the army gives up. */
    public boolean postpone(Raid raid) {
        if (raid.tries() + 1 >= SIEGE_PATIENCE) return false;
        sieges.put(raid.colony(), new Raid(raid.nation(), raid.colony(), raid.strength(), world.day + 1, raid.tries() + 1));
        return true;
    }

    // Trade.

    public int travelDays(Nation colony, Nation nation) {
        return Math.max(1, (int) Math.round(distance(colony, nation) / DAILY_MARCH));
    }

    /** Coins of the nation for one load. */
    public int price(Nation nation, String item, boolean selling) {
        double bronze = world.price(item) * (selling ? NEED_BONUS : 1.0);
        return Math.max(1, (int) Math.round(bronze / nation.coinValue()));
    }

    /** One load at a time per nation, in each direction. */
    public boolean isBusy(Nation colony, Nation nation, boolean selling) {
        return routes.stream().anyMatch(r -> r.colony == colony.id && r.nation == nation.id && r.selling == selling);
    }

    /** The caller has already taken the goods or the coins. */
    public Route send(Nation colony, Nation nation, boolean selling) {
        String item = selling ? nation.needs : nation.makes;
        Route route = new Route(nextRoute++, colony.id, nation.id, selling, item, LOAD, price(nation, item, selling));
        routes.add(route);
        return route;
    }

    private void travel(Route route, Random random, List<News> news) {
        Nation colony = world.nations.get(route.colony);
        Nation nation = world.nations.get(route.nation);
        if (colony == null || nation == null) {
            route.state = Route.State.PAID;
            return;
        }
        if (route.state == Route.State.RESERVED) {
            route.state = Route.State.TRAVELLING;
            route.arrives = world.day + travelDays(colony, nation);
        } else if (route.state == Route.State.TRAVELLING && world.day >= route.arrives) {
            route.state = Route.State.DELIVERED;
            double danger = world.isAtWar(nation) ? 0.25 : 0.06;
            if (random.nextDouble() < danger) {
                route.lost = 0.5;
                news.add(new News(world.day, 2, "Bandidos atacaram a caravana entre " + colony.name + " e " + nation.name + ". Metade da carga se perdeu."));
            } else {
                news.add(new News(world.day, 2, route.selling
                    ? "A carga de " + colony.name + " chegou a " + nation.name + ". O pagamento espera na colônia."
                    : "A encomenda de " + nation.name + " chegou a " + colony.name + "."));
            }
            if (route.selling) world.changeNeeds(nation, random);
        }
    }

    public List<Route> delivered(Nation colony, Nation nation) {
        return routes.stream().filter(r -> r.colony == colony.id && r.nation == nation.id && r.state == Route.State.DELIVERED).toList();
    }

    private static double distance(Nation a, Nation b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    private static String worstReason(Relation relation) {
        return relation.memories.stream().min(Comparator.comparingInt(Relation.Memory::value)).map(Relation.Memory::reason).orElse("sem dizer o motivo");
    }
}
