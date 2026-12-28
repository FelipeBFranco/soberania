package io.github.felipebfranco.soberania.bridge.tiers;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.compat.UltimineCompat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/** Many blocks at one blow, and the drops that come to whoever broke them. Each block is broken as if the player had broken it alone, so claims and colonies have their say about each. */
final class AreaMining {
    private record Area(ServerLevel level, BlockPos center, float hardest, Item tool, ArrayDeque<BlockPos> left) {}

    /** What each player may take of a tick, in nanoseconds: the server has 50 million for everything. */
    private static final long SHARE = 8_000_000;
    /** Blows still being widened. Past this many, which only happens when the server cannot keep up, a blow breaks one block. */
    private static final int MOST = 6;
    private static final int FARTHEST = 24;

    /** What everybody broke and is still to be widened. */
    private static final Map<UUID, ArrayDeque<Area>> WAITING = new HashMap<>();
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
        ArrayDeque<Area> areas = WAITING.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        if (areas.size() < MOST) areas.add(new Area(player.serverLevel(), pos.immutable(), hardest, tool.getItem(), around(pos, face(player, pos), reach, player.getBlockY())));
    }

    private static Direction face(ServerPlayer player, BlockPos pos) {
        HitResult seen = player.pick(player.blockInteractionRange() + 1, 1, false);
        if (seen instanceof BlockHitResult hit && seen.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos)) return hit.getDirection();
        return Direction.getNearest(player.getLookAngle()).getOpposite();
    }

    /** A bit of the area each tick, so that no blow stops the server: a whole one takes a few ticks at most. */
    static void tick(ServerPlayer player) {
        if (WAITING.isEmpty()) return;
        ArrayDeque<Area> areas = WAITING.get(player.getUUID());
        if (areas == null) return;
        ServerLevel level = player.serverLevel();
        ItemStack tool = player.getMainHandItem();
        areas.removeIf(area -> area.level != level || area.tool != tool.getItem() || !player.isAlive() || !area.center.closerToCenterThan(player.position(), FARTHEST));
        basket = new ArrayList<>();
        experience = 0;
        AreaEnchantments.begin(tool);
        long end = System.nanoTime() + SHARE;
        try {
            while (!areas.isEmpty() && System.nanoTime() < end) {
                Area area = areas.peek();
                BlockPos pos = area.left.poll();
                if (pos == null) areas.remove();
                else if (mayBreak(player, level, pos, area.hardest, tool)) player.gameMode.destroyBlock(pos);
            }
        } finally {
            AreaEnchantments.end();
            if (areas.isEmpty()) WAITING.remove(player.getUUID());
            List<ItemStack> gathered = basket;
            basket = null;
            hand(player, gathered, experience);
        }
    }

    private static ArrayDeque<BlockPos> around(BlockPos center, Direction face, int reach, int feet) {
        int low = ToolRules.lowest(center.getY(), feet, reach), side = reach * 2;
        BlockPos from, to;
        if (face.getAxis().isVertical()) {
            from = center.offset(-reach, 0, -reach);
            to = center.offset(reach, 0, reach);
        } else {
            int x = face.getAxis() == Direction.Axis.X ? 0 : reach, z = reach - x;
            from = new BlockPos(center.getX() - x, low, center.getZ() - z);
            to = new BlockPos(center.getX() + x, low + side, center.getZ() + z);
        }
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) if (!pos.equals(center)) all.add(pos.immutable());
        // From the block that was hit outwards.
        all.sort(Comparator.comparingDouble(center::distSqr));
        return new ArrayDeque<>(all);
    }

    /** Only what the tool is made for. Chests, machines and whatever else keeps something inside are broken one by one, on purpose. */
    private static boolean mayBreak(ServerPlayer player, ServerLevel level, BlockPos pos, float hardest, ItemStack tool) {
        if (!level.isLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.hasBlockEntity()) return false;
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0 && hardness <= hardest && tool.getDestroySpeed(state) > 1 && tool.isCorrectToolForDrops(state) && level.mayInteract(player, pos);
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

    static void forget(UUID player) {
        WAITING.remove(player);
    }

    static void clear() {
        WAITING.clear();
    }
}
