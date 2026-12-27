package io.github.felipebfranco.soberania.bridge.mixin;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Xaero's World Map asks the game for its texture and then paints on whatever is bound. When some other mod binds a texture behind the game's back,
 * the game believes the right one is there already and does nothing; the map paints on a smaller one, gets an OpenGL error 1281 or 1282 and closes the
 * game. It happened after a few trips between dimensions. So the map's texture is bound for real, right before each upload.
 */
@Pseudo
@Mixin(targets = "xaero.map.graphics.TextureUpload", remap = false)
public abstract class MapUploadMixin {
    @Shadow protected int glTexture;

    @Inject(method = "run", at = @At(value = "INVOKE", target = "Lxaero/map/graphics/TextureUpload;upload()V"), remap = false, require = 0)
    private void soberania$bindForReal(CallbackInfo info) {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, glTexture);
    }
}
