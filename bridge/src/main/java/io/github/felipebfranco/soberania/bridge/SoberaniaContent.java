package io.github.felipebfranco.soberania.bridge;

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

    private SoberaniaContent() {}

    static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(NPC.get(), SoberaniaNpc.attributes().build()));
    }
}
