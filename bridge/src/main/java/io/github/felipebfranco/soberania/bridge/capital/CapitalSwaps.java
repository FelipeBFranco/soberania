package io.github.felipebfranco.soberania.bridge.capital;

import com.google.gson.Gson;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What changed from one drawing of the capital to the next, block by block, for the cities already standing.
 * Written by {@code tools/capital/gerar_conserto.py} as {@code /capital/conserto-<number>.json}.
 */
final class CapitalSwaps {
    /** The newest one. A city built now already has them all. */
    static final int LATEST = 1;
    /** What the game itself changes in a block that nobody touched: a door left open, a stair that turned a corner. */
    private static final Set<Property<?>> RESTLESS = Set.of(BlockStateProperties.OPEN, BlockStateProperties.POWERED, BlockStateProperties.STAIRS_SHAPE, BlockStateProperties.WATERLOGGED);

    record Swap(BlockPos pos, BlockState from, BlockState to) {}

    private record Line(int x, int y, int z, String de, String para, int grupo) {}

    private record File(int largura, int comprimento, List<Line> trocas) {}

    private CapitalSwaps() {}

    /** The changes of one version, in the plan's own coordinates. Those of a same door come together, to be all made or none. Empty for a city of another size.
     * With a block that no longer exists, the change it belongs to is left out. */
    static List<List<Swap>> read(int number, @Nullable BlockPos size, HolderLookup.Provider registries) throws IOException {
        File file;
        try (InputStream in = CapitalSwaps.class.getResourceAsStream("/capital/conserto-" + number + ".json")) {
            if (in == null) throw new IOException("missing repair " + number);
            file = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), File.class);
        }
        if (size == null || size.getX() != file.largura || size.getZ() != file.comprimento) return List.of();
        Map<Integer, List<Swap>> groups = new LinkedHashMap<>();
        Set<Integer> broken = new HashSet<>();
        int alone = 0;
        for (Line line : file.trocas) {
            int group = line.grupo == 0 ? --alone : line.grupo;
            BlockState from = parse(line.de, registries);
            BlockState to = parse(line.para, registries);
            if (from == null || to == null) broken.add(group);
            else groups.computeIfAbsent(group, g -> new ArrayList<>()).add(new Swap(new BlockPos(line.x, line.y, line.z), from, to));
        }
        groups.keySet().removeAll(broken);
        return List.copyOf(groups.values());
    }

    private static @Nullable BlockState parse(String text, HolderLookup.Provider registries) {
        try {
            return BlockStateParser.parseForBlock(registries.lookupOrThrow(Registries.BLOCK), text, false).blockState();
        } catch (CommandSyntaxException e) {
            SoberaniaBridge.LOG.warn("Capital repair: unknown block {}", text);
            return null;
        }
    }

    /** Whether the block is still the one the city was given. */
    static boolean isStill(BlockState there, BlockState given) {
        if (there == given) return true;
        if (!there.is(given.getBlock())) return false;
        for (Property<?> property : given.getProperties()) {
            if (!RESTLESS.contains(property) && !there.getValue(property).equals(given.getValue(property))) return false;
        }
        return true;
    }
}
