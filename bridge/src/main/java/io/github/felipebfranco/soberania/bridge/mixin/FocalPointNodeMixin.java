package io.github.felipebfranco.soberania.bridge.mixin;

import hellfirepvp.astralsorcery.common.focal.node.FocalPointNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Astral Sorcery registers a focal point while its chunk is still being generated, and on the point's first tick clears the
 * plants around it. That asks for chunks that are not ready, so the server thread stands still until they are: half a second
 * to two seconds each time someone explores. The first tick now waits for the chunks; the clearing itself is unchanged.
 */
@Pseudo
@Mixin(targets = "hellfirepvp.astralsorcery.common.focal.node.BasicFocalPointNode", remap = false)
public abstract class FocalPointNodeMixin {
    /** The clearing reaches 12 blocks from the point, and a cleared block tells its neighbours. */
    @Unique
    private static final int soberania$REACH = 14;

    @Inject(method = "tick(Lnet/minecraft/server/level/ServerLevel;)V", at = @At("HEAD"), cancellable = true)
    private void soberania$waitForChunks(ServerLevel level, CallbackInfo callback) {
        FocalPointNode node = (FocalPointNode) (Object) this;
        if (node.getTicksExisted() > 0) return;
        BlockPos pos = node.getPos().toBlockPos(0);
        for (int x = SectionPos.blockToSectionCoord(pos.getX() - soberania$REACH); x <= SectionPos.blockToSectionCoord(pos.getX() + soberania$REACH); x++) {
            for (int z = SectionPos.blockToSectionCoord(pos.getZ() - soberania$REACH); z <= SectionPos.blockToSectionCoord(pos.getZ() + soberania$REACH); z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) {
                    callback.cancel();
                    return;
                }
            }
        }
    }
}
