package io.github.felipebfranco.soberania.bridge;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/** Reads {@code data/<ns>/<folder>/*.json} with a codec. A broken file is logged and skipped; the others still load. */
public final class JsonDefinitions<T> extends SimpleJsonResourceReloadListener {
    private final String folder;
    private final Codec<T> codec;
    private final HolderLookup.Provider registries;
    private final Consumer<Map<ResourceLocation, T>> target;

    public JsonDefinitions(String folder, Codec<T> codec, HolderLookup.Provider registries, Consumer<Map<ResourceLocation, T>> target) {
        super(new Gson(), folder);
        this.folder = folder;
        this.codec = codec;
        this.registries = registries;
        this.target = target;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        RegistryOps<JsonElement> ops = registries.createSerializationContext(JsonOps.INSTANCE);
        Map<ResourceLocation, T> loaded = new TreeMap<>();
        files.forEach((id, json) -> codec.parse(ops, json)
            .resultOrPartial(error -> SoberaniaBridge.LOG.error("[{}] {}: {}", folder, id, error))
            .ifPresent(value -> loaded.put(id, value)));
        SoberaniaBridge.LOG.info("[{}] {} of {} files loaded", folder, loaded.size(), files.size());
        target.accept(Map.copyOf(loaded));
    }
}
