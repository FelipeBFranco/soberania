package io.github.felipebfranco.soberania.bridge.tiers;

import com.mojang.serialization.Codec;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The kingdom's metals in the game's registries: ores, ingots, blocks, imperial decrees, tools and armor. Recipes with other mods' items are the pack's (kubejs). */
public final class TierContent {
    private static final String NAMESPACE = "soberania";
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, NAMESPACE);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, NAMESPACE);
    private static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, NAMESPACE);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, NAMESPACE);

    /** Saved with the chunk: the last round of veins it was given. */
    static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> VEINS = ATTACHMENTS.register("veios", () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());

    /** Saved with the player: the gauge of the armor and how long each power still rests. */
    static final DeferredHolder<AttachmentType<?>, AttachmentType<PowerState>> POWERS = ATTACHMENTS.register("poderes_dos_metais", () -> AttachmentType.builder(() -> new PowerState()).serialize(PowerState.CODEC).copyOnDeath().build());

    static final Map<RoyalMetal, DeferredHolder<Block, Block>> ORES = new EnumMap<>(RoyalMetal.class);
    private static final Map<RoyalMetal, DeferredHolder<Item, Item>> INGOTS = new EnumMap<>(RoyalMetal.class);

    static {
        for (RoyalMetal metal : RoyalMetal.values()) add(metal);
        DeferredHolder<Item, Item> alloy = ITEMS.register("liga_da_coroa", () -> new Item(precious()));
        ITEMS.register("cetro_da_coroa", () -> {
            Tier tier = tier(RoyalMetal.CROWN, "liga_da_coroa", alloy);
            Item.Properties properties = precious().component(DataComponents.UNBREAKABLE, new Unbreakable(true)).attributes(DiggerItem.createAttributes(tier, 3, -2.2F));
            return new CrownTool(tier, TagKey.create(Registries.BLOCK, id("mineable/cetro_da_coroa")), properties);
        });
    }

    private TierContent() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        MATERIALS.register(modBus);
        ATTACHMENTS.register(modBus);
    }

    private static void add(RoyalMetal metal) {
        String name = metal.id;
        SoundType rock = switch (metal) {
            case STIFLERITA -> SoundType.DEEPSLATE;
            case VELARITA -> SoundType.NETHER_ORE;
            case SOBERANIO -> SoundType.STONE;
        };
        ORES.put(metal, block("minerio_de_" + name, () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(20 + 10 * metal.ordinal(), 1200).sound(rock)));
        block("bloco_de_" + name, () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(30, 1200).sound(SoundType.NETHERITE_BLOCK));
        ITEMS.register(name + (metal == RoyalMetal.SOBERANIO ? "_bruto" : "_bruta"), () -> new Item(precious()));
        DeferredHolder<Item, Item> ingot = ITEMS.register("lingote_de_" + name, () -> new Item(precious()));
        INGOTS.put(metal, ingot);
        ITEMS.register("decreto_de_" + name, () -> new Item(precious().stacksTo(16)));

        tool("espada_de_" + name, metal, (tier, item) -> new SwordItem(tier, item.attributes(SwordItem.createAttributes(tier, 3, -2.4F))));
        tool("picareta_de_" + name, metal, (tier, item) -> new PickaxeItem(tier, item.attributes(PickaxeItem.createAttributes(tier, 1, -2.8F))));
        tool("machado_de_" + name, metal, (tier, item) -> new AxeItem(tier, item.attributes(AxeItem.createAttributes(tier, 5, -3.0F))));
        tool("pa_de_" + name, metal, (tier, item) -> new ShovelItem(tier, item.attributes(ShovelItem.createAttributes(tier, 1.5F, -3.0F))));
        // A hoe hits for one, whatever it is made of.
        tool("enxada_de_" + name, metal, (tier, item) -> new HoeItem(tier, item.attributes(HoeItem.createAttributes(tier, -metal.tool.damage(), 0))));

        RoyalMetal.Armor armor = metal.armor;
        DeferredHolder<ArmorMaterial, ArmorMaterial> material = MATERIALS.register(name, () -> {
            Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
            defense.put(ArmorItem.Type.BOOTS, armor.boots());
            defense.put(ArmorItem.Type.LEGGINGS, armor.leggings());
            defense.put(ArmorItem.Type.CHESTPLATE, armor.chestplate());
            defense.put(ArmorItem.Type.HELMET, armor.helmet());
            defense.put(ArmorItem.Type.BODY, armor.chestplate());
            return new ArmorMaterial(defense, metal.tool.enchantment(), SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(ingot.get()),
                List.of(new ArmorMaterial.Layer(id(name)), new ArmorMaterial.Layer(id(name), "_brilho", false)), armor.toughness(), armor.knockback());
        });
        piece("elmo_de_" + name, metal, material, ArmorItem.Type.HELMET);
        piece("peitoral_de_" + name, metal, material, ArmorItem.Type.CHESTPLATE);
        piece("calca_de_" + name, metal, material, ArmorItem.Type.LEGGINGS);
        piece("botas_de_" + name, metal, material, ArmorItem.Type.BOOTS);
    }

    private interface ToolMaker {
        Item make(Tier tier, Item.Properties properties);
    }

    private static void tool(String name, RoyalMetal metal, ToolMaker maker) {
        ITEMS.register(name, () -> maker.make(tier(metal.tool, metal.id, INGOTS.get(metal)), lasting(metal)));
    }

    private static void piece(String name, RoyalMetal metal, DeferredHolder<ArmorMaterial, ArmorMaterial> material, ArmorItem.Type type) {
        ITEMS.register(name, () -> new RoyalArmor(metal, material, type, precious().component(DataComponents.UNBREAKABLE, new Unbreakable(true)).durability(type.getDurability(metal.armor.wear()))));
    }

    private static DeferredHolder<Block, Block> block(String name, Supplier<BlockBehaviour.Properties> properties) {
        DeferredHolder<Block, Block> block = BLOCKS.register(name, () -> new Block(properties.get()));
        ITEMS.register(name, () -> new BlockItem(block.get(), precious()));
        return block;
    }

    private static Tier tier(RoyalMetal.Tool tool, String name, Supplier<Item> repair) {
        TagKey<Block> tooHard = TagKey.create(Registries.BLOCK, id("incorrect_for_" + name + "_tool"));
        return new SimpleTier(tooHard, tool.uses(), tool.speed(), tool.damage(), tool.enchantment(), () -> Ingredient.of(repair.get()));
    }

    /** Lava and fire do not take it: too much work to lose. */
    private static Item.Properties precious() {
        return new Item.Properties().fireResistant().rarity(Rarity.EPIC);
    }

    private static Item.Properties lasting(RoyalMetal metal) {
        return metal.perks.sovereign() ? precious().component(DataComponents.UNBREAKABLE, new Unbreakable(true)) : precious();
    }

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(NAMESPACE, path);
    }
}
