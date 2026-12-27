package io.github.felipebfranco.soberania.bridge.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

/**
 * What the barrier's light is drawn with: hidden by what is in front of it, but leaving no mark of its own depth. The cells, their rims and the
 * ring all lie on the same wall, and with it they would fight over every dot.
 */
final class BarrierLight extends RenderType {
    static final RenderType TYPE = create("soberania_barreira", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
        CompositeState.builder()
            .setShaderState(POSITION_COLOR_SHADER)
            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setCullState(NO_CULL)
            .setWriteMaskState(COLOR_WRITE)
            .createCompositeState(false));

    private BarrierLight(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sorted, Runnable before, Runnable after) {
        super(name, format, mode, size, crumbling, sorted, before, after);
    }
}
