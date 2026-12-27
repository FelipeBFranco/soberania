package io.github.felipebfranco.soberania.bridge.tiers;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.compat.UltimineCompat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/** Many blocks at one blow, and the drops that come to whoever broke them. Each block is broken as if the player had broken it alone, so claims and colonies have their say about each. */
final class AreaMining {
    private record Area(BlockPos center, Direction face, int reach, float hardest, ItemStack tool) {}

    /** What everybody broke this tick and is still to be widened. */
    private static final Map<UUID, Area> WAITING = new HashMap<>();
    /** The area being broken now gathers here what it drops. */
    private static List<ItemStack> basket;
    private static int experience;

    private AreaMining() {}

    /** Whether the blocks breaking now are the neighbors of the one the player broke. */
    static boolean isRunning() {
        return basket != null;
    }

    /** The block the player broke. Sneaking breaks only that one. */
    static void broke(ServerPlayer player, BlockPos pos, BlockState state, ItemStack tool) {
        int reach = player.isShiftKeyDown() ? 0 : ToolMode.reach(tool);
        if (reach == 0 || UltimineCompat.isInUse(player)) return;
        float hardness = state.getDestroySpeed(player.level(), pos);
        float hardest = Math.max(hardness * BridgeConfig.TOOLS.areaHarder.get().floatValue(), BridgeConfig.TOOLS.areaAlways.get().floatValue());
        WAITING.putIfAbsent(player.getUUID(), new Area(pos.immutable(), face(player, pos), reach, hardest, tool));
    }

    private static Direction face(ServerPlayer player, BlockPos pos) {
        HitResult seen = player.pick(player.blockInteractionRange() + 1, 1, false);
        if (seen instanceof BlockHitResult hit && seen.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos)) return hit.getDirection();
        return Direction.getNearest(player.getLookAngle()).getOpposite();
    }

    static void tick(ServerPlayer player) {
        if (WAITING.isEmpty()) return;
        Area area = WAITING.remove(player.getUUID());
        if (area == null || player.getMainHandItem() != area.tool) return;
        ServerLevel level = player.serverLevel();
        basket = new ArrayList<>();
        experience = 0;
        try {
            int low = ToolRules.lowest(area.center.getY(), player.getBlockY(), area.reach), side = area.reach * 2;
            BlockPos from, to;
            if (area.face.getAxis().isVertical()) {
                from = area.center.offset(-area.reach, 0, -area.reach);
                to = area.center.offset(area.reach, 0, area.reach);
            } else {
                int x = area.face.getAxis() == Direction.Axis.X ? 0 : area.reach, z = area.reach - x;
                from = new BlockPos(area.center.getX() - x, low, area.center.getZ() - z);
                to = new BlockPos(area.center.getX() + x, low + side, area.center.getZ() + z);
            }
            for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
                if (mayBreak(player, level, pos, area)) player.gameMode.destroyBlock(pos.immutable());
            }
        } finally {
            List<ItemStack> gathered = basket;
            basket = null;
            hand(player, gathered, experience);
        }
    }

    /** Only what the tool is made for. Chests, machines and whatever else keeps something inside are broken one by one, on purpose. */
    private static boolean mayBreak(ServerPlayer player, ServerLevel level, BlockPos pos, Area area) {
        if (!level.isLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.hasBlockEntity()) return false;
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0 && hardness <= area.hardest && area.tool.getDestroySpeed(state) > 1 && area.tool.isCorrectToolForDrops(state) && level.mayInteract(player, pos);
    }

    // --- drops ---

    static void pull(BlockDropsEvent event, ServerPlayer player) {
        List<ItemStack> into = isRunning() ? basket : new ArrayList<>();
        for (ItemEntity drop : event.getDrops()) into.add(drop.getItem());
        event.getDrops().clear();
        int points = event.getDroppedExperience();
        event.setDroppedExperience(0);
        if (isRunning()) experience += points;
        else hand(player, into, points);
    }

    /** At the player's feet, ready to be picked up: what does not fit in the bag stays there. */
    private static void hand(ServerPlayer player, List<ItemStack> drops, int points) {
        List<ItemStack> piles = new ArrayList<>();
        for (ItemStack drop : drops) {
            for (ItemStack pile : piles) {
                if (drop.isEmpty()) break;
                if (!ItemStack.isSameItemSameComponents(pile, drop)) continue;
                int moved = Math.min(drop.getCount(), pile.getMaxStackSize() - pile.getCount());
                pile.grow(moved);
                drop.shrink(moved);
            }
            if (!drop.isEmpty()) piles.add(drop);
        }
        for (ItemStack pile : piles) {
            ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getY() + 0.2, player.getZ(), pile, 0, 0, 0);
            item.setNoPickUpDelay();
            player.level().addFreshEntity(item);
        }
        if (points > 0) ExperienceOrb.award(player.serverLevel(), player.position(), points);
    }

    static void clear() {
        WAITING.clear();
    }
}
