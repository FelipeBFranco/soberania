package io.github.felipebfranco.soberania.bridge.mixin;

import java.util.concurrent.TimeUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ars Additions looks for the exploration scroll's structure in a thread of its own, but then asks the level for the finished
 * chunk, and that makes the server thread stand still until the chunk is generated: 2 to 3.5 seconds each time someone opens
 * the chest of a ruined portal. Here the locating thread waits for the chunks instead, and the server keeps ticking.
 */
@Pseudo
@Mixin(targets = "com.github.jarva.arsadditions.server.util.LocateUtil", remap = false)
public abstract class ExplorationScrollMixin {
    @Inject(method = "findBlockPos", at = @At("HEAD"), cancellable = true)
    private static void soberania$findWithoutBlocking(ServerLevel level, Structure structure, BlockPos pos, CallbackInfoReturnable<BlockPos> callback) {
        if (level.getServer().isSameThread()) return;
        ChunkAccess found = soberania$await(level, pos);
        if (found == null) {
            callback.setReturnValue(pos.atY(level.getSeaLevel()));
            return;
        }
        StructureStart start = found.getStartForStructure(structure);
        if (start != null && start.isValid()) {
            BoundingBox box = start.getBoundingBox();
            RandomSource random = RandomSource.create();
            for (int i = 0; i < 5; i++) {
                BlockPos at = new BlockPos(random.nextIntBetweenInclusive(box.minX(), box.maxX()), random.nextIntBetweenInclusive(box.minY(), box.maxY()), random.nextIntBetweenInclusive(box.minZ(), box.maxZ()));
                BlockPos safe = soberania$safeIn(level, soberania$await(level, at), at, at.getY(), box.minY());
                if (safe != null) {
                    callback.setReturnValue(safe);
                    return;
                }
            }
        }
        BlockPos surface = soberania$safeIn(level, found, pos, level.getMaxBuildHeight() - 1, level.getMinBuildHeight());
        callback.setReturnValue(surface != null ? surface : pos.atY(level.getSeaLevel()));
    }

    /** The finished chunk, waited for by the locating thread. Null if it does not come. */
    @Unique
    private static ChunkAccess soberania$await(ServerLevel level, BlockPos pos) {
        try {
            return level.getChunkSource().getChunkFuture(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()), ChunkStatus.FULL, true)
                .get(60, TimeUnit.SECONDS).orElse(null);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /** The highest floor with two free blocks above it, near the position and without leaving its chunk. */
    @Unique
    private static BlockPos soberania$safeIn(ServerLevel level, ChunkAccess chunk, BlockPos near, int top, int bottom) {
        if (chunk == null) return null;
        for (BlockPos.MutableBlockPos column : BlockPos.spiralAround(near, 10, Direction.NORTH, Direction.EAST)) {
            if (SectionPos.blockToSectionCoord(column.getX()) != chunk.getPos().x || SectionPos.blockToSectionCoord(column.getZ()) != chunk.getPos().z) continue;
            BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(column.getX(), top, column.getZ());
            boolean head = chunk.getBlockState(at).isAir();
            boolean feet = chunk.getBlockState(at.move(Direction.DOWN)).isAir();
            while (at.getY() > Math.max(bottom, level.getMinBuildHeight() + 1)) {
                boolean ground = chunk.getBlockState(at.move(Direction.DOWN)).isAir();
                if (!ground && feet && head) return at.above().immutable();
                head = feet;
                feet = ground;
            }
        }
        return null;
    }
}
