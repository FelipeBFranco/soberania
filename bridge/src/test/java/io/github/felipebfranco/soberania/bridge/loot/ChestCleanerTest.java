package io.github.felipebfranco.soberania.bridge.loot;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootTable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/** How many replacements a chest gets, which tables are left alone, and that the pack's file loads. No game running. */
public final class ChestCleanerTest {
    private static int checks;

    /** @param args the pack's limpeza_de_baus file */
    public static void main(String[] args) throws Exception {
        check(ChestCleaner.swaps(1, 10, 2, 3) == 1, "one stack out, one in");
        check(ChestCleaner.swaps(9, 10, 2, 3) == 2, "a full chest gets at most two");
        check(ChestCleaner.swaps(9, 0, 2, 3) == 3, "a chest of nothing but junk is not left bare");
        check(ChestCleaner.swaps(1, 0, 2, 3) == 1, "never more stacks than were taken");

        check(ChestCleaner.applies(ResourceLocation.parse("minecraft:chests/simple_dungeon")), "a dungeon chest");
        check(ChestCleaner.applies(ResourceLocation.parse("um_mod_novo:qualquer/coisa")), "a mod nobody listed");
        check(!ChestCleaner.applies(ResourceLocation.parse("soberania:kits/inicio")), "our own tables");
        check(!ChestCleaner.applies(ResourceLocation.parse("minecraft:dispensers/trial_chambers/water")), "dispensers");
        check(!ChestCleaner.applies(ResourceLocation.parse("minecraft:pots/trial_chambers/corridor")), "pots");

        ChestCleaner.Rules rules = ChestCleaner.Rules.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(Path.of(args[0])))).getOrThrow();
        Set<ResourceLocation> seen = new HashSet<>();
        for (ChestCleaner.Place place : rules.places()) for (ResourceLocation chest : place.chests()) check(seen.add(chest), chest + " in one place only");
        check(seen.size() > 700, "the pack's chests are all there");
        check(rules.fixed().size() > 5, "something to put in the chests that have no table");

        ResourceKey<LootTable> table = rules.empty().get("tlc");
        check(table != null, "the castle's empty chests have a table");
        CompoundTag bare = new CompoundTag();
        bare.put("Items", new ListTag());
        check(ChestCleaner.fill(bare, table) && bare.getString("LootTable").equals(table.location().toString()), "an empty chest gets the table");
        check(!ChestCleaner.fill(bare, table), "a chest with a table keeps its own");
        check(!ChestCleaner.fill(new CompoundTag(), null), "structures nobody listed stay as they are");
        CompoundTag full = new CompoundTag();
        ListTag items = new ListTag();
        items.add(new CompoundTag());
        full.put("Items", items);
        check(!ChestCleaner.fill(full, table) && !full.contains("LootTable"), "a chest with items stays as it is");
        System.out.println("ChestCleanerTest: " + checks + " checks passed");
    }

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }
}
