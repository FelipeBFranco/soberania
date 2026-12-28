package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** More Utils gives the price back when an ability is banned. An endless price was never paid, and would make the maximum endless. */
@Pseudo
@Mixin(targets = "com.github.wal_bos.moreutils.util.MoreUtilsPurge", remap = false)
public abstract class PurgeRefundMixin {
    @ModifyReturnValue(method = "getSkillRefundAmount", at = @At("RETURN"), require = 0)
    private static double soberania$onlyWhatWasPaid(double price) {
        return Double.isFinite(price) ? price : 0;
    }
}
