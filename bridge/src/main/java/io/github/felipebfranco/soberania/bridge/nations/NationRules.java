package io.github.felipebfranco.soberania.bridge.nations;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.felipebfranco.soberania.bridge.nations.core.Culture;
import io.github.felipebfranco.soberania.bridge.nations.core.NationWorld;
import io.github.felipebfranco.soberania.bridge.nations.core.WorldEvent;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Peoples and events, read from {@code data/<ns>/cultures} and {@code data/<ns>/world_events}. */
public final class NationRules {
    /** Names and lore stay in files; the core never sees the game's classes, so its codecs live here. */
    private record CultureFile(String formal, String people, double aggression, double commerce, double honor, String raiders, int color, List<String> nations,
                               List<String> houses, List<String> rulers, List<Culture.Coin> coins, Map<String, Integer> goods) {}

    private static final Codec<Culture.Coin> COIN = RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.fieldOf("singular").forGetter(Culture.Coin::singular),
        Codec.STRING.fieldOf("plural").forGetter(Culture.Coin::plural)
    ).apply(i, Culture.Coin::new));

    private static final Codec<List<String>> NAMES = Codec.STRING.listOf(1, 64);

    static final Codec<CultureFile> CULTURE = RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.optionalFieldOf("formal", "").forGetter(CultureFile::formal),
        Codec.STRING.fieldOf("people").forGetter(CultureFile::people),
        Codec.doubleRange(0, 1).fieldOf("aggression").forGetter(CultureFile::aggression),
        Codec.doubleRange(0, 1).fieldOf("commerce").forGetter(CultureFile::commerce),
        Codec.doubleRange(0, 1).fieldOf("honor").forGetter(CultureFile::honor),
        Codec.STRING.fieldOf("raiders").forGetter(CultureFile::raiders),
        Codec.INT.fieldOf("color").forGetter(CultureFile::color),
        NAMES.fieldOf("nations").forGetter(CultureFile::nations),
        NAMES.fieldOf("houses").forGetter(CultureFile::houses),
        NAMES.fieldOf("rulers").forGetter(CultureFile::rulers),
        COIN.listOf(1, 64).fieldOf("coins").forGetter(CultureFile::coins),
        Codec.unboundedMap(Codec.STRING, Codec.intRange(1, 100_000)).fieldOf("goods").forGetter(CultureFile::goods)
    ).apply(i, CultureFile::new));

    static final Codec<WorldEvent> EVENT = RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.fieldOf("text").forGetter(WorldEvent::text),
        Codec.intRange(1, 100).optionalFieldOf("weight", 1).forGetter(WorldEvent::weight),
        effect("population").forGetter(WorldEvent::population),
        effect("food").forGetter(WorldEvent::food),
        effect("treasury").forGetter(WorldEvent::treasury),
        effect("army").forGetter(WorldEvent::army),
        Codec.doubleRange(-50, 50).optionalFieldOf("stability", 0.0).forGetter(WorldEvent::stability)
    ).apply(i, WorldEvent::new));

    private static Map<String, Culture> cultures = Map.of();
    private static List<WorldEvent> events = List.of();

    private NationRules() {}

    private static com.mojang.serialization.MapCodec<Double> effect(String name) {
        return Codec.doubleRange(-0.9, 5).optionalFieldOf(name, 0.0);
    }

    public static Codec<Culture> cultureCodec() {
        return CULTURE.xmap(NationRules::toCulture, c -> new CultureFile(c.formal(), c.people(), c.aggression(), c.commerce(), c.honor(), c.raiders(),
            c.color(), c.nations(), c.houses(), c.rulers(), c.coins(), c.goods()));
    }

    public static Codec<WorldEvent> eventCodec() {
        return EVENT;
    }

    private static Culture toCulture(CultureFile f) {
        return new Culture("", f.formal, f.people, f.aggression, f.commerce, f.honor, f.raiders, f.color, f.nations, f.houses, f.rulers, f.coins, f.goods);
    }

    public static void replaceCultures(Map<ResourceLocation, Culture> loaded) {
        Map<String, Culture> next = new TreeMap<>();
        loaded.forEach((id, c) -> next.put(id.toString(), new Culture(id.toString(), c.formal(), c.people(), c.aggression(), c.commerce(), c.honor(), c.raiders(),
            c.color(), c.nations(), c.houses(), c.rulers(), c.coins(), c.goods())));
        cultures = Map.copyOf(next);
    }

    public static void replaceEvents(Map<ResourceLocation, WorldEvent> loaded) {
        events = new TreeMap<>(loaded).values().stream().toList();
    }

    static void apply(NationWorld world) {
        world.rules(cultures, events);
    }

    static Culture culture(String id) {
        return cultures.get(id);
    }
}
