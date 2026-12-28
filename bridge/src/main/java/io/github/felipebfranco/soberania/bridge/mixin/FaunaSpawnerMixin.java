package io.github.felipebfranco.soberania.bridge.mixin;

import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fauna Engine looks for a place to spawn animals in every chunk within 128 blocks of a player, ready or not, and reading a
 * chunk that is still being generated holds the server thread until it is done. A chunk is now tried only when it and its
 * neighbours are ready, which comes a moment later.
 */
@Pseudo
@Mixin(targets = "net.magister.liberanimalium.spawn.FaunaSpawner", remap = false)
public abstract class FaunaSpawnerMixin {
    @Inject(method = "chunksNear", at = @At("RETURN"))
    private static void soberania$onlyReadyChunks(CallbackInfoReturnable<Set<ChunkPos>> callback, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) ServerLevel level) {
        callback.getReturnValue().removeIf(chunk -> !soberania$ready(level, chunk));
    }

    @Unique
    private static boolean soberania$ready(ServerLevel level, ChunkPos chunk) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (level.getChunkSource().getChunkNow(chunk.x + x, chunk.z + z) == null) return false;
        return true;
    }
}
