package io.github.felipebfranco.soberania.bridge.nations;

import io.github.felipebfranco.soberania.bridge.nations.core.ColonyDiplomacy;
import io.github.felipebfranco.soberania.bridge.nations.core.Contract;
import io.github.felipebfranco.soberania.bridge.nations.core.Nation;
import io.github.felipebfranco.soberania.bridge.nations.core.NationWorld;
import io.github.felipebfranco.soberania.bridge.nations.core.News;
import io.github.felipebfranco.soberania.bridge.nations.core.Proposal;
import io.github.felipebfranco.soberania.bridge.nations.core.Raid;
import io.github.felipebfranco.soberania.bridge.nations.core.Relation;
import io.github.felipebfranco.soberania.bridge.nations.core.Route;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/** The kingdoms of this world, saved with it. */
public final class NationData extends SavedData {
    private static final String FILE = "soberania_nacoes";
    /** Raise it when the format changes, and convert the older ones in {@link #load}. */
    private static final int VERSION = 1;

    public final NationWorld world = new NationWorld();
    public final ColonyDiplomacy diplomacy = new ColonyDiplomacy(world);
    final List<KingdomWar> wars = new ArrayList<>();
    /** The job each player is doing for a nation. */
    final Map<UUID, Contract> contracts = new HashMap<>();
    /** Where each nation's border post stands. */
    final Map<Integer, BlockPos> posts = new HashMap<>();
    /** Silver kept for players who were away when their war ended. */
    final Map<UUID, Integer> owed = new HashMap<>();
    /** The game day of the last step. */
    long lastDay = -1;

    public static NationData of(MinecraftServer server) {
        NationData data = server.overworld().getDataStorage().computeIfAbsent(new Factory<>(NationData::new, NationData::load), FILE);
        NationRules.apply(data.world);
        return data;
    }

    // Saving.

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("version", VERSION);
        tag.putLong("seed", world.seed);
        tag.putInt("day", world.day);
        tag.putInt("next_id", world.nextId);
        tag.putLong("last_day", lastDay);
        tag.put("nations", list(world.nations.values(), NationData::saveNation));
        tag.put("relations", list(world.relations.entrySet(), entry -> {
            CompoundTag out = saveRelation(entry.getValue());
            out.putLong("pair", entry.getKey());
            return out;
        }));
        tag.put("chronicle", list(world.chronicle, news -> {
            CompoundTag out = new CompoundTag();
            out.putInt("day", news.day());
            out.putInt("weight", news.weight());
            out.putString("text", news.text());
            return out;
        }));
        tag.put("proposals", list(diplomacy.proposals.values(), proposal -> {
            CompoundTag out = new CompoundTag();
            out.putString("kind", proposal.kind().name());
            out.putInt("nation", proposal.nation());
            out.putInt("colony", proposal.colony());
            out.putInt("amount", proposal.amount());
            out.putInt("day", proposal.day());
            out.putBoolean("haggled", proposal.haggled());
            return out;
        }));
        tag.put("agendas", list(diplomacy.agendas.entrySet(), entry -> {
            CompoundTag out = new CompoundTag();
            out.putInt("colony", entry.getKey());
            out.putInt("founded", entry.getValue().founded);
            out.putInt("last_envoy", entry.getValue().lastEnvoy);
            out.putInt("last_raid", entry.getValue().lastRaid);
            out.putInt("last_tribute", entry.getValue().lastTribute);
            return out;
        }));
        tag.put("sieges", list(diplomacy.sieges.values(), raid -> {
            CompoundTag out = new CompoundTag();
            out.putInt("nation", raid.nation());
            out.putInt("colony", raid.colony());
            out.putDouble("strength", raid.strength());
            out.putInt("day", raid.day());
            out.putInt("tries", raid.tries());
            return out;
        }));
        tag.put("routes", list(diplomacy.routes, NationData::saveRoute));
        tag.putInt("next_route", diplomacy.nextRoute);
        tag.put("contracts", list(contracts.entrySet(), entry -> {
            CompoundTag out = new CompoundTag();
            Contract c = entry.getValue();
            out.putUUID("who", entry.getKey());
            out.putInt("nation", c.nation);
            out.putInt("prey", c.prey);
            out.putInt("coins", c.coins);
            out.putInt("until", c.until);
            out.putInt("done", c.done);
            return out;
        }));
        tag.put("posts", list(posts.entrySet(), entry -> {
            CompoundTag out = new CompoundTag();
            out.putInt("nation", entry.getKey());
            out.putLong("pos", entry.getValue().asLong());
            return out;
        }));
        tag.put("wars", list(wars, NationData::saveWar));
        tag.put("owed", list(owed.entrySet(), entry -> {
            CompoundTag out = new CompoundTag();
            out.putUUID("who", entry.getKey());
            out.putInt("silver", entry.getValue());
            return out;
        }));
        return tag;
    }

    private static CompoundTag saveNation(Nation n) {
        CompoundTag out = new CompoundTag();
        out.putInt("id", n.id);
        out.putString("culture", n.culture);
        out.putInt("colony", n.colony);
        out.putString("name", n.name);
        out.putString("house", n.house);
        out.putString("ruler", n.ruler);
        out.putString("title", n.title);
        out.putString("coin", n.coin);
        out.putString("coins", n.coins);
        out.putString("makes", n.makes);
        out.putString("needs", n.needs);
        out.putInt("color", n.color);
        out.putInt("x", n.x);
        out.putInt("z", n.z);
        out.putDouble("aggression", n.aggression);
        out.putDouble("commerce", n.commerce);
        out.putDouble("honor", n.honor);
        out.putDouble("population", n.population);
        out.putDouble("food", n.food);
        out.putDouble("army", n.army);
        out.putDouble("treasury", n.treasury);
        out.putDouble("stability", n.stability);
        out.putInt("land", n.land);
        out.putInt("last_fall", n.lastFall);
        return out;
    }

    private static CompoundTag saveRelation(Relation r) {
        CompoundTag out = new CompoundTag();
        out.putString("state", r.state.name());
        out.putInt("since", r.since);
        out.putInt("until", r.until);
        out.putDouble("score", r.score);
        out.putInt("aggressor", r.aggressor);
        out.put("memories", list(r.memories, memory -> {
            CompoundTag m = new CompoundTag();
            m.putString("reason", memory.reason());
            m.putInt("value", memory.value());
            m.putInt("until", memory.until());
            return m;
        }));
        return out;
    }

    private static CompoundTag saveRoute(Route r) {
        CompoundTag out = new CompoundTag();
        out.putInt("id", r.id);
        out.putInt("colony", r.colony);
        out.putInt("nation", r.nation);
        out.putBoolean("selling", r.selling);
        out.putString("item", r.item);
        out.putInt("count", r.count);
        out.putInt("coins", r.coins);
        out.putString("state", r.state.name());
        out.putInt("arrives", r.arrives);
        out.putDouble("lost", r.lost);
        return out;
    }

    private static CompoundTag saveWar(KingdomWar w) {
        CompoundTag out = new CompoundTag();
        out.putIntArray("sides", w.sides);
        out.putIntArray("points", w.points);
        out.putUUID("payer", w.payers[0]);
        out.putUUID("other_payer", w.payers[1]);
        out.putInt("stake", w.stake);
        out.putInt("state", w.state);
        out.putLong("starts", w.starts);
        out.putLong("ends", w.ends);
        return out;
    }

    private static <T> ListTag list(Collection<T> values, Function<T, CompoundTag> save) {
        ListTag list = new ListTag();
        for (T value : values) list.add(save.apply(value));
        return list;
    }

    // Loading.

    private static NationData load(CompoundTag tag, HolderLookup.Provider registries) {
        NationData data = new NationData();
        NationWorld world = data.world;
        world.seed = tag.getLong("seed");
        world.day = tag.getInt("day");
        world.nextId = tag.getInt("next_id");
        data.lastDay = tag.getLong("last_day");
        each(tag, "nations", t -> {
            Nation nation = loadNation(t);
            world.nations.put(nation.id, nation);
        });
        each(tag, "relations", t -> world.relations.put(t.getLong("pair"), loadRelation(t)));
        each(tag, "chronicle", t -> world.chronicle.add(new News(t.getInt("day"), t.getInt("weight"), t.getString("text"))));
        each(tag, "proposals", t -> data.diplomacy.proposals.put(t.getInt("colony"), new Proposal(Proposal.Kind.valueOf(t.getString("kind")),
            t.getInt("nation"), t.getInt("colony"), t.getInt("amount"), t.getInt("day"), t.getBoolean("haggled"))));
        each(tag, "sieges", t -> data.diplomacy.sieges.put(t.getInt("colony"),
            new Raid(t.getInt("nation"), t.getInt("colony"), t.getDouble("strength"), t.getInt("day"), t.getInt("tries"))));
        each(tag, "agendas", t -> {
            ColonyDiplomacy.Agenda agenda = new ColonyDiplomacy.Agenda();
            agenda.founded = t.getInt("founded");
            agenda.lastEnvoy = t.getInt("last_envoy");
            agenda.lastRaid = t.getInt("last_raid");
            agenda.lastTribute = t.getInt("last_tribute");
            data.diplomacy.agendas.put(t.getInt("colony"), agenda);
        });
        each(tag, "routes", t -> {
            Route route = new Route(t.getInt("id"), t.getInt("colony"), t.getInt("nation"), t.getBoolean("selling"), t.getString("item"),
                t.getInt("count"), t.getInt("coins"));
            route.state = Route.State.valueOf(t.getString("state"));
            route.arrives = t.getInt("arrives");
            route.lost = t.getDouble("lost");
            data.diplomacy.routes.add(route);
        });
        data.diplomacy.nextRoute = Math.max(1, tag.getInt("next_route"));
        each(tag, "wars", t -> {
            int[] sides = t.getIntArray("sides");
            KingdomWar war = new KingdomWar(sides[0], sides[1], t.getUUID("payer"), t.getUUID("other_payer"), t.getInt("stake"), t.getLong("ends"));
            System.arraycopy(t.getIntArray("points"), 0, war.points, 0, 2);
            war.state = t.getInt("state");
            war.starts = t.getLong("starts");
            // The clock of who is online starts again with the server.
            war.seen[0] = war.seen[1] = KingdomWar.NOT_YET;
            data.wars.add(war);
        });
        each(tag, "contracts", t -> {
            Contract contract = new Contract(t.getInt("nation"), t.getInt("prey"), t.getInt("coins"), t.getInt("until"));
            contract.done = t.getInt("done");
            data.contracts.put(t.getUUID("who"), contract);
        });
        each(tag, "posts", t -> data.posts.put(t.getInt("nation"), BlockPos.of(t.getLong("pos"))));
        each(tag, "owed", t -> data.owed.put(t.getUUID("who"), t.getInt("silver")));
        return data;
    }

    private static Nation loadNation(CompoundTag t) {
        Nation n = new Nation(t.getInt("id"), t.getString("culture"), t.getInt("colony"));
        n.name = t.getString("name");
        n.house = t.getString("house");
        n.title = t.getString("title");
        n.ruler = t.getString("ruler");
        n.coin = t.getString("coin");
        n.coins = t.getString("coins");
        n.makes = t.getString("makes");
        n.needs = t.getString("needs");
        n.color = t.getInt("color");
        n.x = t.getInt("x");
        n.z = t.getInt("z");
        n.aggression = t.getDouble("aggression");
        n.commerce = t.getDouble("commerce");
        n.honor = t.getDouble("honor");
        n.population = t.getDouble("population");
        n.food = t.getDouble("food");
        n.army = t.getDouble("army");
        n.treasury = t.getDouble("treasury");
        n.stability = t.getDouble("stability");
        n.land = t.getInt("land");
        n.lastFall = t.getInt("last_fall");
        return n;
    }

    private static Relation loadRelation(CompoundTag t) {
        Relation r = new Relation();
        r.state = Relation.State.valueOf(t.getString("state"));
        r.since = t.getInt("since");
        r.until = t.getInt("until");
        r.score = t.getDouble("score");
        r.aggressor = t.getInt("aggressor");
        each(t, "memories", m -> r.memories.add(new Relation.Memory(m.getString("reason"), m.getInt("value"), m.getInt("until"))));
        return r;
    }

    private static void each(CompoundTag tag, String name, Consumer<CompoundTag> load) {
        for (Tag entry : tag.getList(name, Tag.TAG_COMPOUND)) load.accept((CompoundTag) entry);
    }
}
