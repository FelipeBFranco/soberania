package io.github.felipebfranco.soberania.bridge;

import io.github.felipebfranco.soberania.bridge.fate.FateTome;
import io.github.felipebfranco.soberania.bridge.nations.NationCoin;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import io.github.felipebfranco.soberania.bridge.shadow.ShadowTamerSkill;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What this mod adds to the game's registries, under the pack's own namespace. */
public final class SoberaniaContent {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, "soberania");

    public static final DeferredHolder<EntityType<?>, EntityType<SoberaniaNpc>> NPC = ENTITIES.register("npc",
        () -> EntityType.Builder.<SoberaniaNpc>of(SoberaniaNpc::new, MobCategory.MISC)
            .sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(8).updateInterval(10).fireImmune().build("soberania:npc"));

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, "soberania");
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, "soberania");

    /** Which nation a coin belongs to. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<NationCoin>> COIN_OF = COMPONENTS.register("moeda_de",
        () -> DataComponentType.<NationCoin>builder().persistent(NationCoin.CODEC).networkSynchronized(NationCoin.STREAM_CODEC).build());

    public static final DeferredHolder<Item, NationCoin.CoinItem> NATION_COIN = ITEMS.register("moeda_de_nacao",
        () -> new NationCoin.CoinItem(new Item.Properties()));

    /** What the imperial guards carry. It does not shoot, and nobody can craft it, find it or see it in a creative tab. */
    public static final DeferredHolder<Item, Item> ARCANE_RIFLE = ITEMS.register("fuzil_arcano",
        () -> new Item(new Item.Properties().stacksTo(1)));

    /** Draws a unique skill for whoever opens it. Only quests give it. */
    public static final DeferredHolder<Item, FateTome> FATE_TOME = ITEMS.register("grimorio_do_destino",
        () -> new FateTome(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant().component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)));

    private static final DeferredRegister<ManasSkill> SKILLS = DeferredRegister.create(SkillAPI.getSkillRegistryKey(), "soberania");

    public static final DeferredHolder<ManasSkill, ShadowTamerSkill> SHADOW_TAMER = SKILLS.register("domador_das_sombras", ShadowTamerSkill::new);

    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, SoberaniaBridge.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> SHADOW_RISES = sound("sombra.surgir");
    public static final DeferredHolder<SoundEvent, SoundEvent> LEGION_RISES = sound("sombra.surgir_todas");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHADOW_RETURNS = sound("sombra.voltar");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHADOW_DIES = sound("sombra.morta");

    private SoberaniaContent() {}

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, name)));
    }

    static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        COMPONENTS.register(modBus);
        ITEMS.register(modBus);
        SKILLS.register(modBus);
        SOUNDS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(NPC.get(), SoberaniaNpc.attributes().build()));
    }
}
