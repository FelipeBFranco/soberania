import com.google.gson.*;
import io.github.felipebfranco.soberania.bridge.nations.core.*;

import java.nio.file.*;
import java.util.*;

/**
 * Vive muitos mundos por muitos dias, sem abrir o jogo, com os povos e acontecimentos do pack. Sai com código 1 se algo fugir do limite.
 * Uso: tools/nacoes/simular.sh [mundos] [dias] [cronica]
 */
public class Simular {
    static final Path DADOS = Path.of("config/openloader/packs/soberania-data/data/soberania");
    static final Map<String, Culture> POVOS = new TreeMap<>();
    static final List<WorldEvent> EVENTOS = new ArrayList<>();
    static boolean falhou;

    public static void main(String[] a) throws Exception {
        int mundos = a.length > 0 ? Integer.parseInt(a[0]) : 300, dias = a.length > 1 ? Integer.parseInt(a[1]) : 1000;
        ler();
        reinos(mundos, dias);
        for (String jeito : List.of("aceita", "recusa", "ignora")) colonia(mundos, jeito);
        if (a.length > 2) cronica();
        if (falhou) System.exit(1);
    }

    static void ler() throws Exception {
        try (var s = Files.newDirectoryStream(DADOS.resolve("cultures"), "*.json")) {
            for (Path p : s) {
                JsonObject o = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                List<Culture.Coin> moedas = new ArrayList<>();
                for (JsonElement e : o.getAsJsonArray("coins")) moedas.add(new Culture.Coin(e.getAsJsonObject().get("singular").getAsString(), e.getAsJsonObject().get("plural").getAsString()));
                Map<String, Integer> bens = new TreeMap<>();
                o.getAsJsonObject("goods").entrySet().forEach(e -> bens.put(e.getKey(), e.getValue().getAsInt()));
                String id = "soberania:" + p.getFileName().toString().replace(".json", "");
                POVOS.put(id, new Culture(id, o.has("formal") ? o.get("formal").getAsString() : "", o.get("people").getAsString(), num(o, "aggression"), num(o, "commerce"), num(o, "honor"), o.get("raiders").getAsString(),
                    o.get("color").getAsInt(), nomes(o, "nations"), nomes(o, "houses"), nomes(o, "rulers"), moedas, bens));
            }
        }
        try (var s = Files.newDirectoryStream(DADOS.resolve("world_events"), "*.json")) {
            List<Path> arquivos = new ArrayList<>();
            s.forEach(arquivos::add);
            Collections.sort(arquivos);
            for (Path p : arquivos) {
                JsonObject o = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                EVENTOS.add(new WorldEvent(o.get("text").getAsString(), o.get("weight").getAsInt(), num(o, "population"), num(o, "food"), num(o, "treasury"), num(o, "army"), num(o, "stability")));
            }
        }
    }

    static double num(JsonObject o, String k) { return o.has(k) ? o.get(k).getAsDouble() : 0; }
    static List<String> nomes(JsonObject o, String k) { List<String> l = new ArrayList<>(); o.getAsJsonArray(k).forEach(e -> l.add(e.getAsString())); return l; }

    static NationWorld mundo(long semente, int nacoes) {
        NationWorld w = new NationWorld();
        w.rules(POVOS, EVENTOS);
        w.populate(semente, nacoes, 0, 0);
        return w;
    }

    static void exige(boolean certo, String o) { if (!certo) { falhou = true; System.out.println("FALHA: " + o); } }

    static void reinos(int mundos, int dias) {
        double guerras = 0, quedas = 0, aliancas = 0, caladosDias = 0;
        int pior = 0, silencio = 0;
        int[] estagios = new int[6];
        for (int s = 0; s < mundos; s++) {
            int n = 4 + s % 5, calado = 0;
            NationWorld w = mundo(s * 7919L + 1, n);
            n = w.nations.size();
            for (int d = 0; d < dias; d++) {
                List<News> hoje = w.step();
                calado = hoje.isEmpty() ? calado + 1 : 0;
                if (hoje.isEmpty()) caladosDias++;
                silencio = Math.max(silencio, calado);
                for (News x : hoje) {
                    if (x.text().contains("declarou guerra")) guerras++;
                    if (x.text().contains(" caiu em ")) quedas++;
                    if (x.text().contains("juraram")) aliancas++;
                }
                int terra = 0;
                for (Nation x : w.nations.values()) {
                    terra += x.land;
                    pior = Math.max(pior, 100 * x.land / (n * NationWorld.LAND_PER_NATION));
                    exige(!Double.isNaN(x.population + x.food + x.army + x.treasury + x.stability) && x.population >= 25, "números de " + x.name + " no dia " + d + " do mundo " + s);
                }
                if (terra != n * NationWorld.LAND_PER_NATION) exige(false, "terra some ou aparece, mundo " + s + " dia " + d);
                if (falhou) return;
            }
            for (Nation x : w.nations.values()) estagios[x.stage()]++;
        }
        double cem = mundos * dias / 100.0;
        System.out.printf("reinos: maior fatia do mapa %d%% | por 100 dias: %.1f guerras, %.1f casas caídas, %.1f alianças | %.0f%% dos dias sem notícia, no máximo %d seguidos | estágios %s%n",
            pior, guerras / cem, quedas / cem, aliancas / cem, 100 * caladosDias / (mundos * dias), silencio, Arrays.toString(estagios));
        exige(pior <= 60, "uma nação tomou " + pior + "% do mapa");
        NationWorld x = mundo(42, 6), y = mundo(42, 6);
        for (int d = 0; d < 300; d++) exige(x.step().equals(y.step()), "a mesma semente deu histórias diferentes no dia " + d);
    }

    static void colonia(int mundos, String jeito) {
        int dias = 200, visitas = 0, maisAtaques = 0;
        double ataques = 0, bronze = 0, rotas = 0;
        Map<Proposal.Kind, Integer> pedidos = new EnumMap<>(Proposal.Kind.class);
        for (int s = 0; s < mundos; s++) {
            NationWorld w = mundo(s + 1, 5 + s % 3);
            for (int d = 0; d < 20; d++) w.step();
            ColonyDiplomacy dip = new ColonyDiplomacy(w);
            Nation c = w.addColony(1, "Vila", 400, 0);
            dip.founded(c);
            int meus = 0;
            Proposal vista = null;
            for (int d = 0; d < dias; d++) {
                w.step();
                c.population = Math.min(60, 4 + d / 4);
                int hoje = dip.step(Set.of(c.id)).raids().size();
                meus += hoje;
                exige(hoje == 0 || d >= 6, "ataque no dia " + d + ", cedo demais");
                Proposal p = dip.proposals.get(c.id);
                if (p != null && p != vista) {
                    if (d < 2) visitas++;
                    pedidos.merge(p.kind(), 1, Integer::sum);
                    vista = p;
                }
                if (p != null && !jeito.equals("ignora")) dip.answer(p, jeito.equals("aceita"));
                for (Nation n : dip.partners(c)) {
                    for (boolean venda : new boolean[]{true, false}) if (!dip.isBusy(c, n, venda)) { dip.send(c, n, venda); rotas++; }
                    for (Route r : dip.delivered(c, n)) { if (r.selling) bronze += r.payout() * n.coinValue(); r.state = Route.State.PAID; }
                }
            }
            ataques += meus;
            maisAtaques = Math.max(maisAtaques, meus);
        }
        double cem = mundos * dias / 100.0;
        System.out.printf("colônia que %s tudo: %s | por 100 dias: %.1f ataques (o pior mundo: %d em %d dias), %.0f cargas, %.0f bronzes | visita logo no começo em %d de %d%n",
            jeito, pedidos, ataques / cem, maisAtaques, dias, rotas / cem, bronze / cem, visitas, mundos);
        exige(visitas == mundos, "nem toda colônia nova recebeu visita");
        exige(ataques / cem <= 5, "ataques demais");
    }

    static void cronica() {
        NationWorld w = mundo(2026, 6);
        for (int d = 0; d < 60; d++) for (News x : w.step()) System.out.println(x.day() + " [" + x.weight() + "] " + x.text());
    }
}
