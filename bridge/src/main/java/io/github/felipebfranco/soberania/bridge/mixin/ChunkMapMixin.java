package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Queue;

/**
 * Lets the server close while terrain is still being generated. A chunk that is not ready puts itself back in the unload queue at
 * once, and on shutdown the game empties that queue with no time limit: it never gets back to the generation the chunk waits for,
 * stays in "Saving worlds" for good and never reaches the final save. Each pass now runs only what was in the queue when it began.
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {
    @WrapOperation(method = "processUnloads", at = @At(value = "INVOKE", target = "Ljava/util/Queue;poll()Ljava/lang/Object;"))
    private Object soberania$onePass(Queue<Runnable> queue, Operation<Object> poll, @Share("left") LocalIntRef left) {
        // The shared value starts at zero: store the count plus one, so that one means "nothing left".
        if (left.get() == 0) left.set(queue.size() + 1);
        if (left.get() == 1) return null;
        left.set(left.get() - 1);
        return poll.call(queue);
    }
}
