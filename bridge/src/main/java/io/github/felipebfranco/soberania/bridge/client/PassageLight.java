package io.github.felipebfranco.soberania.bridge.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** What the passage to the capital is drawn with: light that shows by day and by night, and that leaves no mark of its own depth. */
final class PassageLight extends RenderType {
    /** Laid over what is there. However many times it is laid, it never gets lighter than its own color. */
    static RenderType painted(ResourceLocation texture) {
        return RenderType.entityTranslucentEmissive(texture);
    }

    /** Added to what is there, as strong as its alpha. The game's own added light forgets the alpha, and would show the square around the circle. */
    static RenderType added(ResourceLocation texture) {
        return create("soberania_passagem", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, true,
            CompositeState.builder()
                .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                .setTextureState(new TextureStateShard(texture, false, false))
                .setTransparencyState(LIGHTNING_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setWriteMaskState(COLOR_WRITE)
                .setOverlayState(OVERLAY)
                .createCompositeState(false));
    }

    private PassageLight(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sorted, Runnable before, Runnable after) {
        super(name, format, mode, size, crumbling, sorted, before, after);
    }
}
