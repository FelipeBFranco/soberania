package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.felipebfranco.soberania.bridge.shadow.Ghosts;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The bearer's own shadows make room for the block. */
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
    @ModifyExpressionValue(method = "canPlace", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;isUnobstructed(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Z"))
    private boolean soberania$shadowsMakeRoom(boolean free, @Local(argsOnly = true) BlockPlaceContext context, @Local(argsOnly = true) BlockState state) {
        return free || Ghosts.leaveRoom(context.getPlayer(), context.getLevel(), state, context.getClickedPos());
    }
}
