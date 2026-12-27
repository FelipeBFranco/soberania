package io.github.felipebfranco.soberania.companheiros.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

/**
 * What the warnings on the floor are drawn with. A shader pack lights an entity like any other thing, and a bright mark on a bright floor turns white.
 * The light of a beacon is the one that every pack keeps in its own colour, so with a pack on the marks borrow it.
 */
final class MarkLight extends RenderType {
    private static final MethodHandle PACK_IN_USE = find();
    private static final Function<ResourceLocation, RenderType> BEACON = Util.memoize(texture -> create("soberania_marca", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 1536, false, true,
        CompositeState.builder()
            .setShaderState(RENDERTYPE_BEACON_BEAM_SHADER)
            .setTextureState(new TextureStateShard(texture, false, false))
            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setCullState(NO_CULL)
            .setWriteMaskState(COLOR_WRITE)
            .createCompositeState(false)));

    private MarkLight(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sorted, Runnable before, Runnable after) {
        super(name, format, mode, size, crumbling, sorted, before, after);
    }

    static RenderType of(ResourceLocation texture) {
        return shaders() ? BEACON.apply(texture) : RenderType.entityTranslucentEmissive(texture, false);
    }

    static boolean shaders() {
        if (PACK_IN_USE == null) return false;
        try {
            return (boolean) PACK_IN_USE.invoke();
        } catch (Throwable broken) {
            return false;
        }
    }

    private static MethodHandle find() {
        if (!ModList.get().isLoaded("iris")) return null;
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            return lookup.findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(lookup.findStatic(api, "getInstance", MethodType.methodType(api)).invoke());
        } catch (Throwable missing) {
            return null;
        }
    }
}
