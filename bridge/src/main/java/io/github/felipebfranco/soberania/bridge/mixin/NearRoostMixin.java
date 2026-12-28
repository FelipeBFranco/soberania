package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * To spawn an animal near its roost, Fauna Engine opens every roost around, also those in chunks still being generated or not
 * loaded at all, and the server thread waits for each. A roost whose chunk is not ready does not count yet.
 */
@Pseudo
@Mixin(targets = "net.magister.liberanimalium.spawn.SpawnCondition$NearRoost", remap = false)
public abstract class NearRoostMixin {
    @WrapOperation(method = "test", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
    private BlockEntity soberania$onlyReady(ServerLevel level, BlockPos pos, Operation<BlockEntity> original) {
        if (level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ())) == null) return null;
        return original.call(level, pos);
    }
}
