package economia;

import com.google.gson.*;
import com.mojang.brigadier.arguments.*;
import com.mojang.serialization.JsonOps;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Só para o servidor de teste. /economia dump | simular <vezes> [filtro] | gerar <estruturas> | abrir <por estrutura>. Lê e escreve na pasta economia/ do servidor. */
@Mod("economia_sonda")
public class Sonda {
    static final Path DIR = Path.of("economia");
    static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    public Sonda() { NeoForge.EVENT_BUS.addListener(this::comandos); }

    void comandos(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("economia").requires(s -> s.hasPermission(4))
            .then(Commands.literal("dump").executes(c -> { corre(() -> dump(c.getSource().getServer())); return 1; }))
            .then(Commands.literal("gerar").then(Commands.argument("quais", StringArgumentType.greedyString())
                .executes(c -> { corre(() -> gerar(c.getSource().getServer(), StringArgumentType.getString(c, "quais"))); return 1; })))
            .then(Commands.literal("abrir").then(Commands.argument("cada", IntegerArgumentType.integer(1))
                .executes(c -> { corre(() -> abrir(c.getSource().getServer(), IntegerArgumentType.getInteger(c, "cada"))); return 1; })))
            .then(Commands.literal("simular").then(Commands.argument("vezes", IntegerArgumentType.integer(1))
                .executes(c -> { corre(() -> simular(c.getSource().getServer(), IntegerArgumentType.getInteger(c, "vezes"), "")); return 1; })
                .then(Commands.argument("filtro", StringArgumentType.greedyString())
                    .executes(c -> { corre(() -> simular(c.getSource().getServer(), IntegerArgumentType.getInteger(c, "vezes"), StringArgumentType.getString(c, "filtro"))); return 1; })))));
    }

    interface Tarefa { void faz() throws Exception; }
    static void corre(Tarefa t) {
        long i = System.currentTimeMillis();
        try { Files.createDirectories(DIR); t.faz(); System.out.println("[economia] FIM em " + (System.currentTimeMillis() - i) + " ms"); }
        catch (Throwable x) { System.out.println("[economia] ERRO " + x); x.printStackTrace(); }
    }

    static void dump(MinecraftServer s) throws Exception {
        var reg = s.registryAccess();
        var ops = reg.createSerializationContext(JsonOps.INSTANCE);
        try (var w = Files.newBufferedWriter(DIR.resolve("itens.jsonl"))) {
            for (Item i : BuiltInRegistries.ITEM) {
                var o = new JsonObject(); var p = i.getDefaultInstance();
                o.addProperty("id", BuiltInRegistries.ITEM.getKey(i).toString());
                o.addProperty("desc", i.getDescriptionId()); o.addProperty("max", i.getDefaultMaxStackSize());
                o.addProperty("raridade", p.getRarity().name()); o.addProperty("bloco", i instanceof BlockItem);
                var f = p.get(DataComponents.FOOD); if (f != null) { o.addProperty("comida", f.nutrition()); o.addProperty("sat", f.saturation()); }
                if (p.isDamageableItem()) o.addProperty("dur", p.getMaxDamage());
                o.addProperty("classe", i.getClass().getName());
                w.write(GSON.toJson(o)); w.newLine();
            }
        }
        var tags = new JsonObject();
        BuiltInRegistries.ITEM.getTags().forEach(t -> { var a = new JsonArray(); t.getSecond().forEach(h -> a.add(h.getRegisteredName())); tags.add(t.getFirst().location().toString(), a); });
        Files.writeString(DIR.resolve("tags.json"), GSON.toJson(tags));
        int ruim = 0, n = 0;
        try (var w = Files.newBufferedWriter(DIR.resolve("receitas.jsonl"))) {
            for (var h : s.getRecipeManager().getRecipes()) {
                var o = new JsonObject(); o.addProperty("id", h.id().toString()); n++;
                try {
                    var r = Recipe.CODEC.encodeStart(ops, h.value());
                    if (r.result().isPresent()) o.add("r", r.result().get()); else { ruim++; o.addProperty("erro", String.valueOf(r.error().get().message())); }
                } catch (Throwable x) { ruim++; o.addProperty("erro", x.toString()); }
                o.addProperty("tipo", String.valueOf(BuiltInRegistries.RECIPE_TYPE.getKey(h.value().getType())));
                try { var p = h.value().getResultItem(reg); if (!p.isEmpty()) { o.addProperty("sai", BuiltInRegistries.ITEM.getKey(p.getItem()).toString()); o.addProperty("qtd", p.getCount()); } } catch (Throwable x) {}
                w.write(GSON.toJson(o)); w.newLine();
            }
        }
        System.out.println("[economia] receitas " + n + " sem json " + ruim);
        int t = 0, tr = 0;
        try (var w = Files.newBufferedWriter(DIR.resolve("loot.jsonl"))) {
            var lr = s.reloadableRegistries().get().registryOrThrow(Registries.LOOT_TABLE);
            var lops = s.reloadableRegistries().get().createSerializationContext(JsonOps.INSTANCE);
            for (var en : lr.entrySet()) {
                var o = new JsonObject(); o.addProperty("id", en.getKey().location().toString()); t++;
                var k = LootContextParamSets.CODEC.encodeStart(JsonOps.INSTANCE, en.getValue().getParamSet()).result().map(JsonElement::getAsString).orElse("?");
                o.addProperty("tipo", String.valueOf(k));
                try { var r = LootTable.DIRECT_CODEC.encodeStart(lops, en.getValue()); if (r.result().isPresent()) o.add("t", r.result().get()); else { tr++; o.addProperty("erro", String.valueOf(r.error().get().message())); } }
                catch (Throwable x) { tr++; o.addProperty("erro", x.toString()); }
                w.write(GSON.toJson(o)); w.newLine();
            }
        }
        System.out.println("[economia] tabelas " + t + " sem json " + tr);
        var est = new JsonObject();
        for (var en : reg.registryOrThrow(Registries.STRUCTURE).entrySet()) {
            var o = new JsonObject(); o.addProperty("tipo", String.valueOf(BuiltInRegistries.STRUCTURE_TYPE.getKey(en.getValue().type())));
            var b = new JsonArray(); en.getValue().biomes().stream().limit(400).forEach(h -> b.add(h.getRegisteredName())); o.add("biomas", b);
            est.add(en.getKey().location().toString(), o);
        }
        var sets = new JsonObject();
        for (var en : reg.registryOrThrow(Registries.STRUCTURE_SET).entrySet()) {
            var o = new JsonObject(); var l = new JsonArray(); en.getValue().structures().forEach(x -> l.add(x.structure().getRegisteredName() + "@" + x.weight())); o.add("e", l);
            var r = net.minecraft.world.level.levelgen.structure.placement.StructurePlacement.CODEC.encodeStart(ops, en.getValue().placement()); r.result().ifPresent(x -> o.add("p", x));
            sets.add(en.getKey().location().toString(), o);
        }
        var tudo = new JsonObject(); tudo.add("estruturas", est); tudo.add("conjuntos", sets);
        Files.writeString(DIR.resolve("estruturas.json"), GSON.toJson(tudo));
        var enc = new JsonObject();
        for (var en : reg.registryOrThrow(Registries.ENCHANTMENT).entrySet()) enc.addProperty(en.getKey().location().toString(), en.getValue().getMaxLevel());
        Files.writeString(DIR.resolve("encantamentos.json"), GSON.toJson(enc));
    }

    // ---- lixo, contado aqui sem usar o código do bridge: ids de lixo.txt mais as regras de equipamento e garrafa d'água
    static final Map<String, String> LIXO = new HashMap<>(); static final Map<String, Integer> FAIXA = new HashMap<>();
    static void regras() throws Exception {
        LIXO.clear(); FAIXA.clear(); Path l = DIR.resolve("lixo.txt"), f = DIR.resolve("faixas.json");
        if (Files.exists(l)) for (String x : Files.readAllLines(l)) { String[] p = x.split("\t"); LIXO.put(p[0], p[1]); }
        if (Files.exists(f)) for (var x : JsonParser.parseString(Files.readString(f)).getAsJsonObject().entrySet()) FAIXA.put(x.getKey(), x.getValue().getAsJsonArray().get(1).getAsInt());
    }
    static boolean lixo(ItemStack p, int faixa) {
        String c = LIXO.get(BuiltInRegistries.ITEM.getKey(p.getItem()).toString());
        if (p.has(DataComponents.CUSTOM_NAME)) return false;
        if (c == null) return (p.is(net.minecraft.world.item.Items.POTION) || p.is(net.minecraft.world.item.Items.SPLASH_POTION) || p.is(net.minecraft.world.item.Items.LINGERING_POTION)) && !p.getOrDefault(DataComponents.POTION_CONTENTS, net.minecraft.world.item.alchemy.PotionContents.EMPTY).hasEffects();
        if (c.equals("sempre")) return true;
        if (c.equals("faixa2")) return faixa > 1;
        return !p.isEnchanted() && p.getComponentsPatch().entrySet().stream().allMatch(e -> e.getKey() == DataComponents.DAMAGE || e.getKey() == DataComponents.ENCHANTMENTS || e.getValue().isEmpty());
    }
    /** O sorteio como o baú recebe: tabela, modificadores de saque e, se o bridge tiver, a limpeza. */
    static java.lang.reflect.Method SORTEIO, LIMPA; static long nsLimpa;
    static List<ItemStack> sorteia(LootTable t, ResourceLocation id, LootParams par, long semente) throws Exception {
        if (SORTEIO == null) {
            SORTEIO = LootTable.class.getDeclaredMethod("getRandomItems", LootContext.class); SORTEIO.setAccessible(true);
            try { LIMPA = Class.forName("io.github.felipebfranco.soberania.bridge.loot.ChestCleaner").getDeclaredMethod("clean", ResourceLocation.class, LootContext.class, List.class); LIMPA.setAccessible(true); } catch (ClassNotFoundException x) { LIMPA = null; }
            System.out.println("[economia] limpeza no bridge: " + (LIMPA != null));
        }
        var c = new LootContext.Builder(par).withOptionalRandomSeed(semente).create(Optional.empty());
        @SuppressWarnings("unchecked") var l = (List<ItemStack>) SORTEIO.invoke(t, c);
        if (LIMPA != null) { long i = System.nanoTime(); LIMPA.invoke(null, id, c, l); nsLimpa += System.nanoTime() - i; }
        return l;
    }

    // ---- baús de verdade: ergue estruturas num mundo plano e abre os baús delas pelo Lootr, com um jogador novo por baú
    static final Map<String, List<net.minecraft.world.level.ChunkPos>> ERGUIDAS = new LinkedHashMap<>();
    static void gerar(MinecraftServer s, String quais) {
        ServerLevel n = s.overworld(); var reg = s.registryAccess().registryOrThrow(Registries.STRUCTURE); var gen = n.getChunkSource().getGenerator(); int i = ERGUIDAS.size();
        for (String q : quais.trim().split(" +")) {
            var e = reg.get(ResourceLocation.parse(q)); if (e == null) { System.out.println("[economia] não existe: " + q); continue; }
            try {
                var aqui = new net.minecraft.world.level.ChunkPos(60 + 40 * (i % 12), 60 + 40 * (i / 12)); i++;
                var ini = e.generate(s.registryAccess(), gen, gen.getBiomeSource(), n.getChunkSource().randomState(), n.getStructureManager(), n.getSeed(), aqui, 0, n, b -> true);
                if (!ini.isValid()) { System.out.println("[economia] não nasceu: " + q); continue; }
                var bb = ini.getBoundingBox(); var ps = net.minecraft.world.level.ChunkPos.rangeClosed(new net.minecraft.world.level.ChunkPos(bb.minX() >> 4, bb.minZ() >> 4), new net.minecraft.world.level.ChunkPos(bb.maxX() >> 4, bb.maxZ() >> 4)).toList();
                ps.forEach(p -> { n.setChunkForced(p.x, p.z, true); n.getChunk(p.x, p.z); });
                for (var p : ps) ini.placeInChunk(n, n.structureManager(), gen, n.getRandom(), new net.minecraft.world.level.levelgen.structure.BoundingBox(p.getMinBlockX(), n.getMinBuildHeight(), p.getMinBlockZ(), p.getMaxBlockX(), n.getMaxBuildHeight(), p.getMaxBlockZ()), p);
                ERGUIDAS.put(q, ps); System.out.println("[economia] erguida " + q + ", " + ps.size() + " pedaços, em " + bb.getCenter().toShortString());
            } catch (Throwable x) { System.out.println("[economia] falhou " + q + ": " + x); }
        }
    }
    static void abrir(MinecraftServer s, int cada) throws Exception {
        regras(); ServerLevel n = s.overworld(); int total = 0, sujos = 0, vazios = 0;
        Class<?> lootr = Class.forName("noobanidus.mods.lootr.common.api.data.ILootrInfoProvider"), enche = Class.forName("noobanidus.mods.lootr.common.api.data.DefaultLootFiller");
        // O Lootr não enche baú para jogador de mentira (LootrSavedData.createInventory): a sonda chama o enchedor que ele chamaria
        var abre = enche.getMethod("unpackLootTable", lootr, net.minecraft.world.entity.player.Player.class, net.minecraft.world.Container.class); Object enchedor = enche.getMethod("getInstance").invoke(null); var tab = lootr.getMethod("getInfoLootTable");
        try (var w = Files.newBufferedWriter(DIR.resolve("abertos.jsonl"))) {
            for (var e : ERGUIDAS.entrySet()) {
                Map<String, Integer> porTabela = new HashMap<>(); int nesta = 0;
                for (var p : e.getValue()) for (var be : List.copyOf(n.getChunk(p.x, p.z).getBlockEntities().values())) {
                    ResourceKey<?> k = null; String via = null;
                    if (lootr.isInstance(be)) { k = (ResourceKey<?>) tab.invoke(be); via = "lootr"; }
                    else if (be instanceof net.minecraft.world.RandomizableContainer r) { k = r.getLootTable(); via = "jogo"; }
                    if (k == null && be instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity r && (be.getBlockState().getBlock() instanceof net.minecraft.world.level.block.ChestBlock || be.getBlockState().getBlock() instanceof net.minecraft.world.level.block.BarrelBlock)) {
                        // sem tabela: os itens vieram escritos no arquivo da estrutura
                        int oc = 0, sj = 0; Map<String, Integer> tem = new TreeMap<>(); for (int q = 0; q < r.getContainerSize(); q++) { var st = r.getItem(q); if (st.isEmpty()) continue; oc++; if (lixo(st, 1)) sj++; tem.merge(BuiltInRegistries.ITEM.getKey(st.getItem()).toString(), st.getCount(), Integer::sum); }
                        if (oc == 0) continue; total++; if (sj > 0) sujos++;
                        var o = new JsonObject(); o.addProperty("estrutura", e.getKey()); o.addProperty("tabela", "(itens fixos)"); o.addProperty("via", "arquivo"); o.addProperty("espacos", oc); o.addProperty("lixo", sj); o.add("itens", GSON.toJsonTree(tem)); w.write(GSON.toJson(o)); w.newLine(); continue;
                    }
                    if (k == null || nesta >= cada || porTabela.merge(k.location().toString(), 1, Integer::sum) > 2) continue;
                    var quem = net.neoforged.neoforge.common.util.FakePlayerFactory.get(n, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "teste" + total)); quem.setPos(Vec3.atCenterOf(be.getBlockPos()));
                    net.minecraft.world.Container c;
                    if (via.equals("lootr")) { c = new net.minecraft.world.SimpleContainer(27); abre.invoke(enchedor, be, quem, c); } else { ((net.minecraft.world.RandomizableContainer) be).unpackLootTable(quem); c = (net.minecraft.world.Container) be; }
                    nesta++; total++;
                    String id = k.location().toString(); int fx = FAIXA.getOrDefault(id, 1), sj = 0; Map<String, Integer> tem = new TreeMap<>(); int oc = 0;
                    for (int q = 0; q < c.getContainerSize(); q++) { var st = c.getItem(q); if (st.isEmpty()) continue; oc++; if (lixo(st, fx)) sj++; tem.merge(BuiltInRegistries.ITEM.getKey(st.getItem()) + (st.isEnchanted() ? "#enc" : ""), st.getCount(), Integer::sum); }
                    if (sj > 0) sujos++; if (oc == 0) vazios++;
                    var o = new JsonObject(); o.addProperty("estrutura", e.getKey()); o.addProperty("tabela", id); o.addProperty("bloco", BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock()).toString()); o.addProperty("via", via); o.addProperty("faixa", FAIXA.getOrDefault(id, 0)); o.addProperty("espacos", oc); o.addProperty("lixo", sj); o.add("itens", GSON.toJsonTree(tem)); w.write(GSON.toJson(o)); w.newLine();
                }
            }
        }
        System.out.println("[economia] abertos " + total + ", com lixo " + sujos + ", vazios " + vazios);
    }

    static final class Soma { long vezes, qtd; int max; }

    static void simular(MinecraftServer s, int vezes, String filtro) throws Exception {
        regras(); nsLimpa = 0; Map<String, Double> valor = new HashMap<>(); Map<String, String> camada = new HashMap<>();
        Path v = DIR.resolve("valores.txt");
        if (Files.exists(v)) for (String l : Files.readAllLines(v)) { String[] p = l.split("\t"); if (p.length >= 2) { valor.put(p[0], Double.parseDouble(p[1])); if (p.length > 2) camada.put(p[0], p[2]); } }
        Path alvos = DIR.resolve("tabelas.txt"); Set<String> so = Files.exists(alvos) ? new HashSet<>(Files.readAllLines(alvos)) : null;
        ServerLevel n = s.overworld(); var lr = s.reloadableRegistries().get().registryOrThrow(Registries.LOOT_TABLE);
        List<ResourceKey<LootTable>> ks = new ArrayList<>(lr.registryKeySet()); ks.sort(Comparator.comparing(k -> k.location().toString()));
        // Um jogador de mentira, sem sorte e no primeiro nível de mundo: o Apotheosis só sorteia para um jogador
        var quem = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(n); int feitas = 0; Random sem = new Random(24);
        try (var w = Files.newBufferedWriter(DIR.resolve("simulado.jsonl"))) {
            for (var k : ks) {
                String id = k.location().toString(); LootTable t = lr.get(k);
                if (so != null ? !so.contains(id) : t.getParamSet() != LootContextParamSets.CHEST && !id.contains("chest")) continue;
                if (!filtro.isEmpty() && !id.contains(filtro)) continue;
                var o = new JsonObject(); o.addProperty("id", id); long ini = System.nanoTime();
                try {
                    var par = new LootParams.Builder(n).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(new BlockPos(0, 64, 0))).withParameter(LootContextParams.THIS_ENTITY, quem).create(LootContextParamSets.CHEST);
                    Map<String, Soma> soma = new TreeMap<>(); double[] vals = new double[vezes]; int[] pil = new int[vezes]; long sujas = 0; int bausSujos = 0; int fx = FAIXA.getOrDefault(id, 1); Set<String> semValor = new TreeSet<>();
                    for (int r = 0; r < vezes; r++) {
                        Map<String, Integer> neste = new HashMap<>(); long sj = 0;
                        for (ItemStack p : sorteia(t, k.location(), par, sem.nextLong())) {
                            if (p.isEmpty()) continue; pil[r]++; if (lixo(p, fx)) sj++;
                            String i = BuiltInRegistries.ITEM.getKey(p.getItem()).toString(); double u = valor.getOrDefault(i, -1d); if (u < 0) { semValor.add(i); u = 0; }
                            ItemEnchantments en = p.getOrDefault(DataComponents.STORED_ENCHANTMENTS, p.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
                            double ex = 0; for (var x : en.entrySet()) ex += valor.getOrDefault("enc:" + x.getKey().getRegisteredName(), 40d) * x.getIntValue();
                            String extra = "";
                            var raro = p.getComponentsPatch().entrySet().stream().filter(x -> String.valueOf(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(x.getKey())).equals("apotheosis:rarity") && x.getValue().isPresent()).findFirst();
                            if (raro.isPresent()) { String q = String.valueOf(raro.get().getValue().get()); for (String z : new String[]{"mythic", "epic", "rare", "uncommon", "common"}) if (q.contains(z)) { extra = "#" + z; ex += valor.getOrDefault("raridade:" + z, 0d); break; } }
                            if (extra.isEmpty() && !en.isEmpty()) extra = "#enc";
                            vals[r] += (u + ex) * p.getCount(); neste.merge(i + extra, p.getCount(), Integer::sum);
                        }
                        sujas += sj; if (sj > 0) bausSujos++;
                        for (var x : neste.entrySet()) { Soma m = soma.computeIfAbsent(x.getKey(), z -> new Soma()); m.vezes++; m.qtd += x.getValue(); m.max = Math.max(m.max, x.getValue()); }
                    }
                    Arrays.sort(vals); double tot = 0; for (double d : vals) tot += d; long tp = 0; for (int d : pil) tp += d;
                    o.addProperty("media", arr(tot / vezes)); o.addProperty("pior", arr(vals[0])); o.addProperty("p10", arr(vals[vezes / 10])); o.addProperty("mediana", arr(vals[vezes / 2]));
                    o.addProperty("p90", arr(vals[Math.min(vezes - 1, vezes * 9 / 10)])); o.addProperty("melhor", arr(vals[vezes - 1])); o.addProperty("pilhas", arr((double) tp / vezes)); o.addProperty("pilhas_max", Arrays.stream(pil).max().orElse(0));
                    // Enche um baú de 27 espaços de verdade, como o jogo e o Lootr fazem, e conta quantos ficaram sem lugar vazio
                    int cheios = 0, vazios = 0; for (int r = 0; r < 50; r++) { var c = new net.minecraft.world.SimpleContainer(27); t.fill(c, par, sem.nextLong()); int oc = 0; for (int q = 0; q < 27; q++) if (!c.getItem(q).isEmpty()) oc++; if (oc == 27) cheios++; if (oc == 0) vazios++; }
                    o.addProperty("cheios", cheios / 50d); o.addProperty("vazios", Arrays.stream(pil).filter(q -> q == 0).count() / (double) vezes); o.addProperty("vazios_reais", vazios / 50d); o.addProperty("lixo_pilhas", arr((double) sujas / vezes)); o.addProperty("lixo_baus", bausSujos / (double) vezes); o.addProperty("transborda", Arrays.stream(pil).filter(q -> q > 27).count() / (double) vezes);
                    var it = new JsonObject(); for (var x : soma.entrySet()) { var a = new JsonArray(); a.add(Math.round(1e4 * x.getValue().vezes / vezes) / 1e4); a.add(arr((double) x.getValue().qtd / vezes)); a.add(x.getValue().max); it.add(x.getKey(), a); }
                    o.add("itens", it); var sv = new JsonArray(); semValor.forEach(sv::add); o.add("sem_valor", sv);
                } catch (Throwable x) { o.addProperty("erro", x.toString()); }
                o.addProperty("ms", (System.nanoTime() - ini) / 1000000); w.write(GSON.toJson(o)); w.newLine(); feitas++;
            }
        }
        System.out.println("[economia] simuladas " + feitas + " tabelas x " + vezes + ", limpeza " + (nsLimpa / 1000 / Math.max(1L, (long) feitas * vezes)) + " microssegundos por baú");
    }
    static double arr(double d) { return Math.round(d * 1000) / 1000d; }
}
