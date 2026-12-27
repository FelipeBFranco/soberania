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

/** Só para o servidor de teste. /economia dump | /economia simular <vezes> [filtro]. Lê e escreve na pasta economia/ do servidor. */
@Mod("economia_sonda")
public class Sonda {
    static final Path DIR = Path.of("economia");
    static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    public Sonda() { NeoForge.EVENT_BUS.addListener(this::comandos); }

    void comandos(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("economia").requires(s -> s.hasPermission(4))
            .then(Commands.literal("dump").executes(c -> { corre(() -> dump(c.getSource().getServer())); return 1; }))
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

    static final class Soma { long vezes, qtd; int max; }

    static void simular(MinecraftServer s, int vezes, String filtro) throws Exception {
        Map<String, Double> valor = new HashMap<>(); Map<String, String> camada = new HashMap<>();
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
                    Map<String, Soma> soma = new TreeMap<>(); double[] vals = new double[vezes]; int[] pil = new int[vezes]; Set<String> semValor = new TreeSet<>();
                    for (int r = 0; r < vezes; r++) {
                        Map<String, Integer> neste = new HashMap<>();
                        for (ItemStack p : t.getRandomItems(par, sem.nextLong())) {
                            if (p.isEmpty()) continue; pil[r]++;
                            String i = BuiltInRegistries.ITEM.getKey(p.getItem()).toString(); double u = valor.getOrDefault(i, -1d); if (u < 0) { semValor.add(i); u = 0; }
                            ItemEnchantments en = p.getOrDefault(DataComponents.STORED_ENCHANTMENTS, p.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
                            double ex = 0; for (var x : en.entrySet()) ex += valor.getOrDefault("enc:" + x.getKey().getRegisteredName(), 40d) * x.getIntValue();
                            String extra = "";
                            var raro = p.getComponentsPatch().entrySet().stream().filter(x -> String.valueOf(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(x.getKey())).equals("apotheosis:rarity") && x.getValue().isPresent()).findFirst();
                            if (raro.isPresent()) { String q = String.valueOf(raro.get().getValue().get()); for (String z : new String[]{"mythic", "epic", "rare", "uncommon", "common"}) if (q.contains(z)) { extra = "#" + z; ex += valor.getOrDefault("raridade:" + z, 0d); break; } }
                            if (extra.isEmpty() && !en.isEmpty()) extra = "#enc";
                            vals[r] += (u + ex) * p.getCount(); neste.merge(i + extra, p.getCount(), Integer::sum);
                        }
                        for (var x : neste.entrySet()) { Soma m = soma.computeIfAbsent(x.getKey(), z -> new Soma()); m.vezes++; m.qtd += x.getValue(); m.max = Math.max(m.max, x.getValue()); }
                    }
                    Arrays.sort(vals); double tot = 0; for (double d : vals) tot += d; long tp = 0; for (int d : pil) tp += d;
                    o.addProperty("media", arr(tot / vezes)); o.addProperty("pior", arr(vals[0])); o.addProperty("p10", arr(vals[vezes / 10])); o.addProperty("mediana", arr(vals[vezes / 2]));
                    o.addProperty("p90", arr(vals[Math.min(vezes - 1, vezes * 9 / 10)])); o.addProperty("melhor", arr(vals[vezes - 1])); o.addProperty("pilhas", arr((double) tp / vezes)); o.addProperty("pilhas_max", Arrays.stream(pil).max().orElse(0));
                    // Enche um baú de 27 espaços de verdade, como o jogo e o Lootr fazem, e conta quantos ficaram sem lugar vazio
                    int cheios = 0; for (int r = 0; r < 50; r++) { var c = new net.minecraft.world.SimpleContainer(27); t.fill(c, par, sem.nextLong()); int oc = 0; for (int q = 0; q < 27; q++) if (!c.getItem(q).isEmpty()) oc++; if (oc == 27) cheios++; }
                    o.addProperty("cheios", cheios / 50d); o.addProperty("transborda", Arrays.stream(pil).filter(q -> q > 27).count() / (double) vezes);
                    var it = new JsonObject(); for (var x : soma.entrySet()) { var a = new JsonArray(); a.add(Math.round(1e4 * x.getValue().vezes / vezes) / 1e4); a.add(arr((double) x.getValue().qtd / vezes)); a.add(x.getValue().max); it.add(x.getKey(), a); }
                    o.add("itens", it); var sv = new JsonArray(); semValor.forEach(sv::add); o.add("sem_valor", sv);
                } catch (Throwable x) { o.addProperty("erro", x.toString()); }
                o.addProperty("ms", (System.nanoTime() - ini) / 1000000); w.write(GSON.toJson(o)); w.newLine(); feitas++;
            }
        }
        System.out.println("[economia] simuladas " + feitas + " tabelas x " + vezes);
    }
    static double arr(double d) { return Math.round(d * 1000) / 1000d; }
}
