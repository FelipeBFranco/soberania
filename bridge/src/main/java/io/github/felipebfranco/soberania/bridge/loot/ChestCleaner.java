package io.github.felipebfranco.soberania.bridge.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.felipebfranco.soberania.bridge.JsonDefinitions;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Takes the junk (rotten flesh, common seeds and saplings, worn wooden tools...) out of every chest the world fills from a
 * loot table and puts something useful of the same place and tier instead. Runs only when a container is being filled, so mob
 * drops, fishing and broken blocks never reach it. Chests whose items are written inside the structure file are cleaned once, when the
 * file is read, and the ones the new dungeons left empty get a table. What is junk is said by item tags; the rest comes from
 * {@code data/<ns>/limpeza_de_baus/*.json}, written by tools/economia/gerar_baus.py.
 */
public final class ChestCleaner {
    private static final TagKey<Item> JUNK = tag("lixo_de_bau");
    /** Raw crops: fine in a pantry, junk from tier 2 up. */
    private static final TagKey<Item> JUNK_FROM_TIER_TWO = tag("lixo_em_bau_bom");
    private static final TagKey<Item> WEAK_GEAR = tag("equipamento_fraco");
    private static final TagKey<Item> KEEP = tag("util_em_bau");

    /** One group of tables that share the tier and the table the replacements come from. */
    record Place(int tier, ResourceKey<LootTable> swap, List<ResourceLocation> chests) {
        static final Codec<Place> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 4).fieldOf("faixa").forGetter(Place::tier),
            ResourceKey.codec(Registries.LOOT_TABLE).fieldOf("troca").forGetter(Place::swap),
            ResourceLocation.CODEC.listOf().optionalFieldOf("baus", List.of()).forGetter(Place::chests)).apply(i, Place::new));
    }

    /** What takes the place of junk in a chest without a loot table. */
    record Fixed(ResourceLocation item, int count) {
        static final Codec<Fixed> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("item").forGetter(Fixed::item),
            Codec.intRange(1, 64).fieldOf("quantos").forGetter(Fixed::count)).apply(i, Fixed::new));
    }

    /**
     * @param swaps at most this many replacements per chest
     * @param least a chest that lost junk never ends with fewer stacks than this, if it had them
     * @param empty mod of the structure to the table its empty chests get
     */
    record Rules(int swaps, int least, Place other, List<Place> places, List<Fixed> fixed, Map<String, ResourceKey<LootTable>> empty) {
        static final Codec<Rules> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(0, 27).fieldOf("trocas").forGetter(Rules::swaps),
            Codec.intRange(0, 27).fieldOf("minimo").forGetter(Rules::least),
            Place.CODEC.fieldOf("outros").forGetter(Rules::other),
            Place.CODEC.listOf().fieldOf("lugares").forGetter(Rules::places),
            Fixed.CODEC.listOf().optionalFieldOf("fixos", List.of()).forGetter(Rules::fixed),
            Codec.unboundedMap(Codec.STRING, ResourceKey.codec(Registries.LOOT_TABLE)).optionalFieldOf("vazios", Map.of()).forGetter(Rules::empty)).apply(i, Rules::new));
    }

    private static volatile Rules rules;
    private static volatile Map<ResourceLocation, Place> places = Map.of();

    private ChestCleaner() {}

    @SubscribeEvent
    public static void addReloadListener(AddReloadListenerEvent event) {
        event.addListener(new JsonDefinitions<>("limpeza_de_baus", Rules.CODEC, event.getRegistryAccess(), ChestCleaner::replace));
    }

    private static void replace(Map<ResourceLocation, Rules> loaded) {
        Map<ResourceLocation, Place> byTable = new HashMap<>();
        Rules last = null;
        for (Rules each : loaded.values()) {
            last = each;
            for (Place place : each.places()) for (ResourceLocation id : place.chests()) byTable.put(id, place);
        }
        places = byTable;
        rules = last;
    }

    /** Called with the final loot, after every loot modifier, just before it goes into the container. */
    public static void clean(LootTable table, Container container, LootContext context, List<ItemStack> loot) {
        if (container instanceof DispenserBlockEntity || container instanceof DecoratedPotBlockEntity) return;
        clean(table.getLootTableId(), context, loot);
    }

    static void clean(ResourceLocation table, LootContext context, List<ItemStack> loot) {
        Rules now = rules;
        if (now == null || loot.isEmpty() || !applies(table)) return;
        Place place = places.getOrDefault(table, now.other());
        int before = loot.size();
        loot.removeIf(stack -> isJunk(stack, place.tier()));
        int removed = before - loot.size();
        if (removed == 0) return;
        int swaps = swaps(removed, loot.size(), now.swaps(), now.least());
        context.getResolver().get(Registries.LOOT_TABLE, place.swap()).ifPresent(swap -> {
            for (int i = 0; i < swaps; i++) roll(swap.value(), context, loot);
        });
    }

    /** The structure file was just read and nobody uses it yet: its chests lose the junk here, once, whatever the number of copies in the world. */
    public static void clean(ResourceLocation structure, List<StructureTemplate.Palette> palettes) {
        Rules now = rules;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (now == null || now.fixed().isEmpty() || server == null || structure.getNamespace().startsWith("soberania") || structure.getPath().startsWith("gametest/")) return;
        ResourceKey<LootTable> table = now.empty().get(structure.getNamespace());
        for (StructureTemplate.Palette palette : palettes) {
            for (StructureTemplate.StructureBlockInfo block : palette.blocks()) {
                CompoundTag chest = block.nbt();
                if (chest == null || !(block.state().getBlock() instanceof ChestBlock || block.state().getBlock() instanceof BarrelBlock)) continue;
                if (fill(chest, table) || !chest.contains("Items", Tag.TAG_LIST)) continue;
                clean(chest.getList("Items", Tag.TAG_COMPOUND), Math.floorMod(block.pos().hashCode() + structure.hashCode(), now.fixed().size()), now, server.registryAccess());
            }
        }
    }

    /** A chest the author left with nothing inside gets a table; one with items or a table of its own stays as it is. */
    static boolean fill(CompoundTag chest, @Nullable ResourceKey<LootTable> table) {
        if (table == null || chest.contains("LootTable") || !chest.getList("Items", Tag.TAG_COMPOUND).isEmpty()) return false;
        chest.remove("Items");
        chest.putString("LootTable", table.location().toString());
        return true;
    }

    private static void clean(ListTag items, int first, Rules now, HolderLookup.Provider registries) {
        List<Byte> free = new ArrayList<>();
        int left = 0;
        for (Iterator<Tag> each = items.iterator(); each.hasNext(); ) {
            CompoundTag item = (CompoundTag) each.next();
            ItemStack stack = ItemStack.parseOptional(registries, item);
            if (stack.isEmpty() || !isJunk(stack, 1)) {
                left++;
                continue;
            }
            free.add(item.getByte("Slot"));
            each.remove();
        }
        int swaps = swaps(free.size(), left, now.swaps(), now.least());
        for (int i = 0; i < swaps; i++) {
            Fixed fixed = now.fixed().get((first + i) % now.fixed().size());
            CompoundTag item = new CompoundTag();
            item.putByte("Slot", free.get(i));
            item.putString("id", fixed.item().toString());
            item.putInt("count", fixed.count());
            items.add(item);
        }
    }

    /** One replacement per stack taken, up to the limit; more only when the chest would look bare. */
    static int swaps(int removed, int left, int most, int least) {
        return Math.min(removed, Math.max(most, least - left));
    }

    /** Our own tables are already chosen by hand; dispensers and pots are not chests even when the container is a copy. */
    static boolean applies(ResourceLocation table) {
        String path = table.getPath();
        return !table.getNamespace().startsWith("soberania") && !path.startsWith("dispensers/") && !path.startsWith("pots/");
    }

    @SuppressWarnings("deprecation") // The raw roll on purpose: the modifiers already ran for this chest.
    private static void roll(LootTable swap, LootContext context, List<ItemStack> loot) {
        swap.getRandomItemsRaw(context, LootTable.createStackSplitter(context.getLevel(), loot::add));
    }

    static boolean isJunk(ItemStack stack, int tier) {
        if (stack.isEmpty()) return true;
        if (stack.has(DataComponents.CUSTOM_NAME) || stack.is(KEEP)) return false;
        if (stack.is(JUNK) || tier > 1 && stack.is(JUNK_FROM_TIER_TWO)) return true;
        if (stack.is(WEAK_GEAR)) return isPlain(stack);
        // a bottle of water; potions of other mods keep their effect in the item itself, not in the component
        return (stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) && !stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).hasEffects();
    }

    /** No enchantment, affix, trim or anything else besides wear. */
    private static boolean isPlain(ItemStack stack) {
        return stack.getComponentsPatch().entrySet().stream().allMatch(e -> e.getKey() == DataComponents.DAMAGE || e.getValue().isEmpty()
            || e.getKey() == DataComponents.ENCHANTMENTS && !stack.isEnchanted());
    }

    private static TagKey<Item> tag(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("soberania", path));
    }
}
