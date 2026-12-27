package io.github.felipebfranco.soberania.bridge.tiers;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/** Where a vein goes inside a chunk. Knows nothing about the game: it asks whether a spot is untouched rock. */
final class Vein {
    /** Coordinates inside the chunk; y is the world's. */
    record Spot(int x, int y, int z) {
        Spot step(int side) {
            return switch (side) {
                case 0 -> new Spot(x + 1, y, z);
                case 1 -> new Spot(x - 1, y, z);
                case 2 -> new Spot(x, y + 1, z);
                case 3 -> new Spot(x, y - 1, z);
                case 4 -> new Spot(x, y, z + 1);
                default -> new Spot(x, y, z - 1);
            };
        }
    }

    interface Rock {
        boolean isNatural(Spot spot);
    }

    static final int TRIES = 24;
    private static final int GROWTH = 12;

    private Vein() {}

    /** The same chunk of the same world always gets the same answer. */
    static long seed(long world, int chunkX, int chunkZ, int salt) {
        long mixed = world ^ chunkX * 341873128712L ^ chunkZ * 132897987541L ^ salt * 0x9E3779B97F4A7C15L;
        mixed = (mixed ^ mixed >>> 30) * 0xBF58476D1CE4E5B9L;
        return mixed ^ mixed >>> 27;
    }

    /** Between two and {@code largest} blocks touching each other, all closed in by rock on every side; empty if no such place was found. */
    static List<Spot> find(RandomGenerator random, int low, int high, int largest, Rock rock) {
        for (int attempt = 0; attempt < TRIES; attempt++) {
            Spot first = new Spot(random.nextInt(1, 15), random.nextInt(low, high + 1), random.nextInt(1, 15));
            if (!isBuried(first, rock)) continue;
            List<Spot> vein = new ArrayList<>(List.of(first));
            int wanted = random.nextInt(2, largest + 1);
            for (int i = 0; i < GROWTH && vein.size() < wanted; i++) {
                Spot next = vein.get(random.nextInt(vein.size())).step(random.nextInt(6));
                if (next.y >= low && next.y <= high && !vein.contains(next) && isBuried(next, rock)) vein.add(next);
            }
            if (vein.size() > 1) return vein;
        }
        return List.of();
    }

    /** What a player built or dug is never closed in by untouched rock on all six sides. The chunk's edge is off limits: next door may not be loaded. */
    private static boolean isBuried(Spot spot, Rock rock) {
        if (spot.x < 1 || spot.x > 14 || spot.z < 1 || spot.z > 14 || !rock.isNatural(spot)) return false;
        for (int side = 0; side < 6; side++) if (!rock.isNatural(spot.step(side))) return false;
        return true;
    }
}
