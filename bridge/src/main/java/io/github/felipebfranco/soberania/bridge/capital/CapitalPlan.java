package io.github.felipebfranco.soberania.bridge.capital;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The capital's blocks, read from the Sponge schematic (version 2) shipped in this jar. */
final class CapitalPlan {
    private static final String FILE = "/capital/capital.schem";
    private static final String MARKER = "soberania:marcador";
    private static final String CENTER = "capital";

    final int width;
    final int height;
    final int length;
    /** Local position of the plaza centre, where players arrive. */
    final BlockPos center;
    final Map<BlockPos, CompoundTag> blockEntities = new HashMap<>();
    final List<NpcSpot> npcs = new ArrayList<>();
    private final BlockState[] palette;
    private final int[] blocks;

    /**
     * Someone's place. {@code key} is unique in the city: the id for the first one, the id and the place for its equals, such as guards.
     * With {@code yaw}, they stand guard looking that way; the others face the plaza.
     */
    record NpcSpot(String id, String key, BlockPos pos, @Nullable Float yaw) {}

    private CapitalPlan(CompoundTag tag, HolderLookup.Provider registries) {
        width = tag.getShort("Width") & 0xFFFF;
        height = tag.getShort("Height") & 0xFFFF;
        length = tag.getShort("Length") & 0xFFFF;
        palette = readPalette(tag.getCompound("Palette"), registries);
        blocks = readBlocks(tag.getByteArray("BlockData"), width * height * length);

        BlockPos plaza = null;
        ListTag list = tag.getList("BlockEntities", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entity = list.getCompound(i).copy();
            int[] at = entity.getIntArray("Pos");
            BlockPos pos = new BlockPos(at[0], at[1], at[2]);
            String id = entity.getString("Id");
            if (id.equals(MARKER)) {
                if (entity.getString("npc").equals(CENTER)) plaza = pos;
                else npcs.add(spot(entity, pos));
                continue;
            }
            entity.remove("Pos");
            entity.remove("Id");
            entity.putString("id", id);
            blockEntities.put(pos, entity);
        }
        center = plaza != null ? plaza : new BlockPos(width / 2, 1, length / 2);
    }

    private NpcSpot spot(CompoundTag marker, BlockPos pos) {
        String id = marker.getString("npc");
        boolean taken = npcs.stream().anyMatch(other -> other.id().equals(id));
        String key = taken ? id + "@" + pos.getX() + "," + pos.getY() + "," + pos.getZ() : id;
        return new NpcSpot(id, key, pos, marker.contains("yaw") ? (float) marker.getInt("yaw") : null);
    }

    /** The city that new worlds get. */
    static CapitalPlan load(HolderLookup.Provider registries) throws IOException {
        return read(registries, FILE);
    }

    /** The city this world already has: older ones keep the drawing they were built from, told apart by their ground size. */
    static CapitalPlan load(HolderLookup.Provider registries, @Nullable BlockPos size) throws IOException {
        String old = size == null ? FILE : "/capital/capital-" + size.getX() + "x" + size.getZ() + ".schem";
        return read(registries, CapitalPlan.class.getResource(old) == null ? FILE : old);
    }

    private static CapitalPlan read(HolderLookup.Provider registries, String file) throws IOException {
        try (InputStream in = CapitalPlan.class.getResourceAsStream(file)) {
            if (in == null) throw new IOException("missing " + file);
            return new CapitalPlan(NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap()), registries);
        }
    }

    BlockState state(int x, int y, int z) {
        return palette[blocks[x + z * width + y * width * length]];
    }

    private static BlockState[] readPalette(CompoundTag tag, HolderLookup.Provider registries) {
        BlockState[] palette = new BlockState[tag.size()];
        for (String key : tag.getAllKeys()) {
            BlockState state = Blocks.AIR.defaultBlockState();
            if (!key.startsWith(MARKER)) {
                try {
                    state = BlockStateParser.parseForBlock(registries.lookupOrThrow(Registries.BLOCK), key, false).blockState();
                } catch (CommandSyntaxException e) {
                    SoberaniaBridge.LOG.warn("Capital: unknown block {}, using air", key);
                }
            }
            palette[tag.getInt(key)] = state;
        }
        return palette;
    }

    private static int[] readBlocks(byte[] data, int count) {
        int[] blocks = new int[count];
        int at = 0;
        for (int i = 0; i < count; i++) {
            int value = 0;
            int shift = 0;
            byte part;
            do {
                part = data[at++];
                value |= (part & 0x7F) << shift;
                shift += 7;
            } while (part < 0);
            blocks[i] = value;
        }
        return blocks;
    }
}
