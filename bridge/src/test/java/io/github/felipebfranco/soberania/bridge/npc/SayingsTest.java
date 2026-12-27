package io.github.felipebfranco.soberania.bridge.npc;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.RandomSource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The guards never say the same line twice in a row, get to say all of them, and every line exists in both languages. No game running. */
public final class SayingsTest {
    private static int checks;

    /** @param args the guard's NPC file */
    public static void main(String[] args) throws Exception {
        JsonArray file = JsonParser.parseString(Files.readString(Path.of(args[0]))).getAsJsonObject().getAsJsonArray("sayings");
        List<String> sayings = new ArrayList<>();
        file.forEach(key -> sayings.add(key.getAsString()));
        check(sayings.size() >= 20, "about 20 lines");
        check(new HashSet<>(sayings).size() == sayings.size(), "no line is listed twice");

        RandomSource random = RandomSource.create(7);
        List<String> fixed = List.copyOf(sayings);
        Set<String> heard = new HashSet<>();
        String last = null;
        boolean repeated = false;
        for (int i = 0; i < 5000; i++) {
            String drawn = Sayings.draw(random, fixed, last);
            repeated |= drawn.equals(last);
            heard.add(drawn);
            last = drawn;
        }
        check(!repeated, "never twice in a row");
        check(heard.size() == sayings.size(), "all of them come up");
        check(Sayings.draw(random, List.of("a"), "a").equals("a"), "a single line is all there is");

        for (String language : List.of("pt_br", "en_us")) {
            String path = "/assets/soberania_bridge/lang/" + language + ".json";
            JsonObject texts = JsonParser.parseString(new String(SayingsTest.class.getResourceAsStream(path).readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : sayings) check(NpcTexts.isKey(key) && texts.has(key), key + " in " + language);
        }
        System.out.println("Frases: " + checks + " verificações, todas certas.");
    }

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }
}
