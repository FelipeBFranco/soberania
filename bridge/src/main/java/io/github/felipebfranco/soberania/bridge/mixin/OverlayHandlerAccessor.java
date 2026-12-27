package io.github.felipebfranco.soberania.bridge.mixin;

import io.github.manasmods.tensura.handler.client.OverlayHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Tells whether Tensura is showing its analysis, which takes the right side of the screen. */
@Mixin(value = OverlayHandler.class, remap = false)
public interface OverlayHandlerAccessor {
    @Accessor("analysisOpacity")
    static float soberania$getAnalysisOpacity() {
        throw new AssertionError();
    }
}
