package io.github.felipebfranco.soberania.bridge.shadow;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;

/** The server sends only the key of each text: whoever reads it must have it, in Portuguese and in English, with the same blanks to fill. */
public final class LegionTextsTest {
    private static final String KEY = "soberania_bridge.sombras.";
    /** Everything that Legions says to the player. */
    private static final String[] SAID = {"nova", "caiu", "morreu_no_lugar", "sem_habilidade", "recusa.fechado", "recusa.desconhecida", "recusa.proibida", "recusa.espaco_preso",
        "recusa.em_recarga", "recusa.em_campo", "recusa.criatura_presa", "recusa.um_chefe", "recusa.agora_nao", "recusa.ja_em_campo", "recusa.vazio", "recusa.ninguem",
        "recusa.ninguem_em_campo", "recusa.nao_esta_em_campo", "recusa.sem_magiculas", "recusa.nao_obedece"};

    public static void main(String[] args) throws IOException {
        JsonObject portuguese = read("pt_br"), english = read("en_us");
        check(keys(portuguese).equals(keys(english)), "as duas línguas têm os mesmos textos");
        for (String said : SAID) {
            check(portuguese.has(KEY + said), "falta em português: " + said);
            String here = portuguese.get(KEY + said).getAsString(), there = english.get(KEY + said).getAsString();
            check(!here.equals(there), "não foi traduzido: " + said);
            check(blanks(here) == blanks(there), "lacunas diferentes: " + said);
        }
        System.out.println("Textos da Legião: " + keys(portuguese).size() + " iguais nas duas línguas, " + SAID.length + " avisos do servidor em português.");
    }

    private static JsonObject read(String language) throws IOException {
        try (Reader file = new InputStreamReader(LegionTextsTest.class.getResourceAsStream("/assets/soberania_bridge/lang/" + language + ".json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(file).getAsJsonObject();
        }
    }

    private static Set<String> keys(JsonObject texts) {
        Set<String> keys = new TreeSet<>(texts.keySet());
        keys.removeIf(key -> !key.startsWith(KEY));
        return keys;
    }

    private static long blanks(String text) {
        return text.chars().filter(letter -> letter == '%').count();
    }

    private static void check(boolean right, String why) {
        if (!right) throw new AssertionError(why);
    }
}
