package io.github.felipebfranco.soberania.bridge.mixin;

import io.github.felipebfranco.soberania.bridge.capital.DoorPairs;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Double doors open together. After the door's own answer: a locked or protected one says no for both. */
@Mixin(DoorBlock.class)
public abstract class DoorBlockMixin {
    @Inject(method = "useWithoutItem", at = @At("RETURN"))
    private void soberania$openTheOtherLeaf(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> callback) {
        if (callback.getReturnValue().consumesAction()) DoorPairs.follow(level, pos);
    }
}
