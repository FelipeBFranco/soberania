package io.github.felipebfranco.soberania.bridge.capital;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import org.jetbrains.annotations.Nullable;

/** Two doors side by side, hinges on the outside, open and close as one. No other mod of the pack does it. */
public final class DoorPairs {
    private DoorPairs() {}

    /** Where the other leaf is, or null if this door stands alone. */
    public static @Nullable BlockPos mate(BlockGetter level, BlockPos pos, BlockState door) {
        if (!(door.getBlock() instanceof DoorBlock)) return null;
        Direction facing = door.getValue(DoorBlock.FACING);
        DoorHingeSide hinge = door.getValue(DoorBlock.HINGE);
        BlockPos beside = pos.relative(hinge == DoorHingeSide.LEFT ? facing.getClockWise() : facing.getCounterClockWise());
        BlockState other = level.getBlockState(beside);
        return other.is(door.getBlock()) && other.getValue(DoorBlock.FACING) == facing && other.getValue(DoorBlock.HINGE) != hinge
            && other.getValue(DoorBlock.HALF) == door.getValue(DoorBlock.HALF) ? beside : null;
    }

    /** Somebody has just opened or closed the door at {@code pos} by hand: the other leaf goes along, without a second sound. */
    public static void follow(Level level, BlockPos pos) {
        if (!BridgeConfig.DOOR_PAIRS.get()) return;
        BlockState door = level.getBlockState(pos);
        BlockPos beside = mate(level, pos, door);
        if (beside == null) return;
        BlockState other = level.getBlockState(beside);
        boolean open = door.getValue(DoorBlock.OPEN);
        if (other.getValue(DoorBlock.OPEN) != open) level.setBlock(beside, other.setValue(DoorBlock.OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
    }
}
