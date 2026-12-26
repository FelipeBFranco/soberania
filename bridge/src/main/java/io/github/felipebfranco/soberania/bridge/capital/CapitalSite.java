package io.github.felipebfranco.soberania.bridge.capital;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.Arrays;

/** Looks for flat, dry land around the origin before any chunk exists, asking only the terrain noise. */
public final class CapitalSite {
    private static final int STEP = 192;
    private static final int RINGS = 6;
    private static final int SAMPLES = 5;
    /** The capital is big enough for a hill to hide between five samples. */
    private static final int CITY_SAMPLES = 7;
    /** Good enough to stop looking: average distance from the middle height, in blocks. */
    private static final double FLAT = 2.5;
    private static final double WATER_PENALTY = 6;

    private CapitalSite() {}

    /** Centre of the best spot; y is the height the streets should have. */
    static BlockPos find(ServerLevel level, int size) {
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        for (int ring = 0; ring <= RINGS; ring++) {
            for (int x = -ring; x <= ring; x++) {
                for (int z = -ring; z <= ring; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != ring) continue;
                    int[] heights = new int[CITY_SAMPLES * CITY_SAMPLES];
                    double score = rate(level, x * STEP, z * STEP, size, heights);
                    if (score < bestScore) {
                        bestScore = score;
                        best = new BlockPos(x * STEP, heights[heights.length / 2], z * STEP);
                    }
                }
            }
            // The further out, the less picky.
            if (bestScore <= FLAT + ring * 0.5) break;
        }
        return best;
    }

    /** Flat, dry land for something small, as close as possible to a point. */
    public static BlockPos near(ServerLevel level, int centerX, int centerZ, int size) {
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        for (int ring = 0; ring <= 4; ring++) {
            for (int x = -ring; x <= ring; x++) {
                for (int z = -ring; z <= ring; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != ring) continue;
                    int[] heights = new int[SAMPLES * SAMPLES];
                    double score = rate(level, centerX + x * size * 2, centerZ + z * size * 2, size, heights);
                    if (score >= bestScore) continue;
                    bestScore = score;
                    best = new BlockPos(centerX + x * size * 2, heights[heights.length / 2] - 1, centerZ + z * size * 2);
                }
            }
            if (bestScore <= 1 + ring * 0.5) break;
        }
        return best;
    }

    private static double rate(ServerLevel level, int centerX, int centerZ, int size, int[] heights) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        RandomState random = level.getChunkSource().randomState();
        int sea = generator.getSeaLevel();
        int wet = 0;
        int side = (int) Math.round(Math.sqrt(heights.length));
        for (int i = 0; i < heights.length; i++) {
            int x = centerX - size / 2 + (i % side) * size / (side - 1);
            int z = centerZ - size / 2 + (i / side) * size / (side - 1);
            heights[i] = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random);
            if (heights[i] < sea) wet++;
        }
        Arrays.sort(heights);
        int middle = heights[heights.length / 2];
        if (middle <= sea) return 1000 + wet;
        double spread = 0;
        for (int height : heights) spread += Math.abs(height - middle);
        return spread / heights.length + wet * WATER_PENALTY / heights.length * SAMPLES;
    }
}
