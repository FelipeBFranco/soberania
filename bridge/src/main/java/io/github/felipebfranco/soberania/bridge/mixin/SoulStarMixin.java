package io.github.felipebfranco.soberania.bridge.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The Soul Star looks for the lich tower on the server's main thread, up to a hundred regions away.
 * Ten regions are already sixteen thousand blocks with the pack's spacing; past that it only freezes the server.
 */
@Pseudo
@Mixin(targets = "com.cerbon.bosses_of_mass_destruction.item.custom.SoulStarItem", remap = false)
public abstract class SoulStarMixin {
    private static final int soberania$REGIONS = 10;

    @ModifyArg(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;findNearestMapStructure(Lnet/minecraft/tags/TagKey;Lnet/minecraft/core/BlockPos;IZ)Lnet/minecraft/core/BlockPos;"), index = 2)
    private int soberania$shorterSearch(int regions) {
        return Math.min(regions, soberania$REGIONS);
    }
}
