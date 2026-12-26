package io.github.felipebfranco.soberania.bridge;

import io.github.felipebfranco.soberania.bridge.nations.NationCoin;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.core.registries.Registries;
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

    private SoberaniaContent() {}

    static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        COMPONENTS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(NPC.get(), SoberaniaNpc.attributes().build()));
    }
}
