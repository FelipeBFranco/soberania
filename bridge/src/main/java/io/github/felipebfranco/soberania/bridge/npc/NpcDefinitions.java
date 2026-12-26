package io.github.felipebfranco.soberania.bridge.npc;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** The NPC files loaded from the datapacks. */
public final class NpcDefinitions {
    private static Map<ResourceLocation, NpcDefinition> all = Map.of();

    private NpcDefinitions() {}

    public static void replace(Map<ResourceLocation, NpcDefinition> definitions) {
        all = definitions;
    }

    public static @Nullable NpcDefinition get(ResourceLocation id) {
        return all.get(id);
    }

    public static Map<ResourceLocation, NpcDefinition> all() {
        return all;
    }
}
