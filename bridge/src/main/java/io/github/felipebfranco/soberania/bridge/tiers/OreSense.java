package io.github.felipebfranco.soberania.bridge.tiers;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** After an ore is mined, its equals nearby glow through the stone. The glow is a block that exists only on the screen of whoever mined: the world never has it. */
final class OreSense {
    /** Ticks between two searches of the same player: mining a vein at full speed does not search at every block. */
    private static final int PAUSE = 10;
    /** A little smaller than the block, not to fight with its faces for the same place. */
    private static final float SIZE = 0.98F;
    private static final int CYAN = 0x5FE6FF;
    private static final Map<UUID, Glow> GLOWS = new HashMap<>();

    private static final class Glow {
        final Level where;
        /** Block to the number of its glow on the player's screen. */
        final Long2IntMap shown = new Long2IntOpenHashMap();
        long until, next;

        Glow(Level where) {
            this.where = where;
        }
    }

    private OreSense() {}

    static void broke(ServerPlayer player, BlockPos pos, BlockState ore) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Glow glow = GLOWS.get(player.getUUID());
        if (glow == null || glow.where != level) GLOWS.put(player.getUUID(), glow = new Glow(level));
        if (now < glow.next) return;
        glow.next = now + PAUSE;
        glow.until = now + BridgeConfig.TOOLS.senseSeconds.get() * 20L;
        List<BlockPos> found = find(level, pos, sameOre(ore));
        Long2IntMap before = new Long2IntOpenHashMap(glow.shown);
        glow.shown.clear();
        for (BlockPos at : found) {
            int id = before.containsKey(at.asLong()) ? before.remove(at.asLong()) : show(player, level, at);
            glow.shown.put(at.asLong(), id);
        }
        hide(player, before);
    }

    /** The same ore in any stone: the common tags say which is which. */
    private static Predicate<BlockState> sameOre(BlockState ore) {
        TagKey<Block> kind = ore.getTags().filter(tag -> tag.location().getNamespace().equals("c") && tag.location().getPath().startsWith("ores/")).findFirst().orElse(null);
        return kind == null ? state -> state.is(ore.getBlock()) : state -> state.is(kind);
    }

    private static List<BlockPos> find(ServerLevel level, BlockPos center, Predicate<BlockState> wanted) {
        int radius = BridgeConfig.TOOLS.senseRadius.get(), most = BridgeConfig.TOOLS.senseMost.get();
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (!at.equals(center) && level.isLoaded(at) && wanted.test(level.getBlockState(at))) found.add(at.immutable());
        }
        if (found.size() <= most) return found;
        found.sort(Comparator.comparingDouble(at -> at.distSqr(center)));
        return found.subList(0, most);
    }

    private static int show(ServerPlayer player, ServerLevel level, BlockPos at) {
        Display.BlockDisplay glow = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
        CompoundTag data = new CompoundTag();
        data.put("block_state", NbtUtils.writeBlockState(level.getBlockState(at)));
        data.putBoolean("Glowing", true);
        data.putInt("glow_color_override", CYAN);
        CompoundTag shape = new CompoundTag();
        shape.put("translation", floats((1 - SIZE) / 2, (1 - SIZE) / 2, (1 - SIZE) / 2));
        shape.put("scale", floats(SIZE, SIZE, SIZE));
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        data.put("transformation", shape);
        glow.load(data);
        glow.setPos(at.getX(), at.getY(), at.getZ());
        player.connection.send(new ClientboundAddEntityPacket(glow, 0, at));
        player.connection.send(new ClientboundSetEntityDataPacket(glow.getId(), glow.getEntityData().getNonDefaultValues()));
        return glow.getId();
    }

    private static ListTag floats(float... numbers) {
        ListTag list = new ListTag();
        for (float number : numbers) list.add(FloatTag.valueOf(number));
        return list;
    }

    private static void hide(ServerPlayer player, Long2IntMap glows) {
        if (!glows.isEmpty()) player.connection.send(new ClientboundRemoveEntitiesPacket(glows.values().toIntArray()));
    }

    /** Whatever was broken stops glowing at once. */
    static void gone(ServerPlayer player, BlockPos pos) {
        if (GLOWS.isEmpty()) return;
        Glow glow = GLOWS.get(player.getUUID());
        if (glow != null && glow.shown.containsKey(pos.asLong())) player.connection.send(new ClientboundRemoveEntitiesPacket(glow.shown.remove(pos.asLong())));
    }

    static void tick(ServerPlayer player) {
        if (GLOWS.isEmpty()) return;
        Glow glow = GLOWS.get(player.getUUID());
        if (glow == null || glow.where == player.level() && player.level().getGameTime() < glow.until) return;
        // In another dimension the screen has already forgotten them.
        if (glow.where == player.level()) hide(player, glow.shown);
        GLOWS.remove(player.getUUID());
    }

    static void forget(UUID player) {
        GLOWS.remove(player);
    }

    static void clear() {
        GLOWS.clear();
    }
}
