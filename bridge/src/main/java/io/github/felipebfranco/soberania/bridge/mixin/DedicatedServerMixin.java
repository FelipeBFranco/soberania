package io.github.felipebfranco.soberania.bridge.mixin;

import net.minecraft.server.dedicated.DedicatedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A dedicated server kills itself when one tick takes longer than {@code max-tick-time} (a minute by default). In a pack this size long
 * pauses are normal, so the limit is always off, as if server.properties said -1, on any machine and whatever the file says.
 */
@Mixin(DedicatedServer.class)
public abstract class DedicatedServerMixin {
    @Inject(method = "getMaxTickLength", at = @At("HEAD"), cancellable = true)
    private void soberania$noTickLimit(CallbackInfoReturnable<Long> cir) {
        cir.setReturnValue(-1L);
    }
}
