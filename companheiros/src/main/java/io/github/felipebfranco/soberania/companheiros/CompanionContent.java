package io.github.felipebfranco.soberania.companheiros;

import io.github.felipebfranco.soberania.companheiros.entity.Companion;
import io.github.felipebfranco.soberania.companheiros.entity.Guardian;
import io.github.felipebfranco.soberania.companheiros.entity.LightBlade;
import io.github.felipebfranco.soberania.companheiros.entity.LightShield;
import io.github.felipebfranco.soberania.companheiros.entity.Mount;
import io.github.felipebfranco.soberania.companheiros.entity.Species;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

/** Entities and their eggs. */
public final class CompanionContent {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, SoberaniaCompanheiros.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SoberaniaCompanheiros.MOD_ID);

    private static final Map<Species, DeferredHolder<EntityType<?>, EntityType<Companion>>> TYPES = new EnumMap<>(Species.class);
    private static final Map<Species, DeferredItem<Item>> EGGS = new EnumMap<>(Species.class);

    public static final DeferredHolder<EntityType<?>, EntityType<LightBlade>> BLADE = ENTITIES.register("espada_solar",
        id -> EntityType.Builder.<LightBlade>of(LightBlade::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(5).updateInterval(1)
            .noSave().noSummon().fireImmune().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<LightShield>> SHIELD = ENTITIES.register("escudo_solar",
        id -> EntityType.Builder.<LightShield>of(LightShield::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(5).updateInterval(4)
            .noSave().noSummon().fireImmune().build(id.toString()));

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
        if (species == Species.ALVORADA) return new Guardian(type(type), level, species);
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
        modBus.addListener(CompanionContent::onAttributes);
        modBus.addListener(CompanionContent::onSpawnPlacements);
        modBus.addListener(CompanionContent::onCreativeTab);
    }

    private static void onAttributes(EntityAttributeCreationEvent event) {
        for (Species species : Species.values()) event.put(type(species).get(), Companion.attributes(species).build());
    }

    private static void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        for (Species species : Species.values()) {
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
        return Animal.checkAnimalSpawnRules(type, level, reason, pos, random);
    }

    private static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) EGGS.values().forEach(event::accept);
    }
}
