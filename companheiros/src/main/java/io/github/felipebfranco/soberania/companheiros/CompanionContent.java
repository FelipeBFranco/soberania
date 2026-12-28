package io.github.felipebfranco.soberania.companheiros;

import io.github.felipebfranco.soberania.companheiros.entity.Companion;
import io.github.felipebfranco.soberania.companheiros.entity.Guardian;
import io.github.felipebfranco.soberania.companheiros.entity.LightBlade;
import io.github.felipebfranco.soberania.companheiros.entity.LightShield;
import io.github.felipebfranco.soberania.companheiros.entity.Mount;
import io.github.felipebfranco.soberania.companheiros.entity.Species;
import io.github.felipebfranco.soberania.companheiros.entity.SunBoss;
import io.github.felipebfranco.soberania.companheiros.entity.SunMark;
import io.github.felipebfranco.soberania.companheiros.temple.SunAltar;
import io.github.felipebfranco.soberania.companheiros.temple.SunAltarEntity;
import io.github.felipebfranco.soberania.companheiros.temple.SunOrb;
import io.github.felipebfranco.soberania.companheiros.temple.SunPact;
import io.github.felipebfranco.soberania.companheiros.wild.Meetings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

/** Entities and their eggs, the altar of the temple and the ember. */
public final class CompanionContent {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, SoberaniaCompanheiros.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SoberaniaCompanheiros.MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SoberaniaCompanheiros.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SoberaniaCompanheiros.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, SoberaniaCompanheiros.MOD_ID);

    private static final Map<Species, DeferredHolder<EntityType<?>, EntityType<Companion>>> TYPES = new EnumMap<>(Species.class);
    private static final Map<Species, DeferredItem<Item>> EGGS = new EnumMap<>(Species.class);

    public static final DeferredHolder<EntityType<?>, EntityType<LightBlade>> BLADE = ENTITIES.register("espada_solar",
        id -> EntityType.Builder.<LightBlade>of(LightBlade::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(5).updateInterval(1)
            .noSave().noSummon().fireImmune().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<LightShield>> SHIELD = ENTITIES.register("escudo_solar",
        id -> EntityType.Builder.<LightShield>of(LightShield::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(5).updateInterval(4)
            .noSave().noSummon().fireImmune().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SunBoss>> BOSS = ENTITIES.register("okami_chefe",
        id -> EntityType.Builder.<SunBoss>of(SunBoss::new, MobCategory.MISC).sized(2.4F, 4.2F).eyeHeight(3.7F).clientTrackingRange(10).updateInterval(2)
            .noSave().noSummon().fireImmune().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SunMark>> MARK = ENTITIES.register("marca_solar",
        id -> EntityType.Builder.<SunMark>of(SunMark::new, MobCategory.MISC).sized(0.5F, 0.1F).clientTrackingRange(6).updateInterval(20)
            .noSave().noSummon().fireImmune().build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SunOrb>> ORB = ENTITIES.register("orbe_solar",
        id -> EntityType.Builder.<SunOrb>of(SunOrb::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(5).updateInterval(2)
            .noSave().noSummon().fireImmune().build(id.toString()));

    public static final DeferredBlock<SunAltar> ALTAR = BLOCKS.registerBlock("altar_do_sol", SunAltar::new, BlockBehaviour.Properties.of()
        .mapColor(MapColor.QUARTZ).strength(-1, 3600000).noLootTable().noOcclusion().sound(SoundType.STONE).pushReaction(PushReaction.BLOCK)
        .isValidSpawn(Blocks::never).lightLevel(state -> state.getValue(SunAltar.STATUS).light()));
    public static final DeferredItem<BlockItem> ALTAR_ITEM = ITEMS.registerSimpleBlockItem(ALTAR, new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SunAltarEntity>> ALTAR_ENTITY = BLOCK_ENTITIES.register("altar_do_sol",
        () -> BlockEntityType.Builder.of(SunAltarEntity::new, ALTAR.get()).build(null));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SunPact.Bond>> BOND = COMPONENTS.registerComponentType("dono",
        builder -> builder.persistent(SunPact.Bond.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(SunPact.Bond.CODEC)));
    public static final DeferredItem<SunPact.Ember> EMBER = ITEMS.registerItem("brasa_do_sol", SunPact.Ember::new,
        new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());

    static {
        for (Species species : Species.values()) {
            TYPES.put(species, ENTITIES.register(species.id(), id -> {
                EntityType.Builder<Companion> builder = EntityType.Builder.<Companion>of((type, level) -> create(species, type, level), MobCategory.CREATURE)
                    .sized(species.width(), species.height()).eyeHeight(species.height() * 0.85F).clientTrackingRange(10);
                if (species.ride() != null) builder.passengerAttachments(new Vec3(0, species.ride().seat(), species.ride().seatForward()));
                return builder.build(id.toString());
            }));
            EGGS.put(species, ITEMS.register("ovo_de_" + species.id(),
                () -> new DeferredSpawnEggItem(type(species), species.eggBack(), species.eggSpots(), new Item.Properties())));
        }
    }

    private CompanionContent() {}

    private static Companion create(Species species, EntityType<Companion> type, Level level) {
        if (species == Species.OKAMI) return new Guardian(type(type), level, species);
        return species.ride() != null ? new Mount(type(type), level, species) : new Companion(type, level, species);
    }

    /** The registry holds every species as a plain companion; the subclass only adds behavior. */
    @SuppressWarnings("unchecked")
    private static <T extends Companion> EntityType<T> type(EntityType<Companion> type) {
        return (EntityType<T>) (EntityType<?>) type;
    }

    public static DeferredHolder<EntityType<?>, EntityType<Companion>> type(Species species) {
        return TYPES.get(species);
    }

    static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        COMPONENTS.register(modBus);
        modBus.addListener(CompanionContent::onAttributes);
        modBus.addListener(CompanionContent::onSpawnPlacements);
        modBus.addListener(CompanionContent::onCreativeTab);
    }

    private static void onAttributes(EntityAttributeCreationEvent event) {
        for (Species species : Species.values()) event.put(type(species).get(), Companion.attributes(species).build());
        event.put(BOSS.get(), SunBoss.attributes().build());
    }

    private static void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        for (Species species : Species.wild()) {
            event.register(type(species).get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> canSpawn(species, type, level, reason, pos, random), RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    /**
     * Where is up to the biome modifiers; this only thins them out. The draw is by chunk and not by try, because the game tries
     * several spots for each animal and would undo the rarity.
     */
    private static boolean canSpawn(Species species, EntityType<? extends Animal> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION) {
            int oneIn = CompanionConfig.oneIn(species);
            if (!CompanionConfig.SPAWN.get() || oneIn == 0) return false;
            long chunk = (pos.getX() >> 4) * 341873128712L + (pos.getZ() >> 4) * 132897987541L + species.ordinal() * 7919L;
            if (RandomSource.create(chunk).nextInt(oneIn) != 0) return false;
        }
        // The game only takes grass; half of their homes are stone, sand and snow.
        return level.getBlockState(pos.below()).is(Meetings.GROUND) && (MobSpawnType.ignoresLightRequirements(reason) || level.getRawBrightness(pos, 0) > 8);
    }

    private static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) EGGS.values().forEach(event::accept);
        if (event.getTabKey() == CreativeModeTabs.OP_BLOCKS && event.hasPermissions()) event.accept(ALTAR_ITEM);
    }
}
