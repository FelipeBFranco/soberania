package io.github.felipebfranco.soberania.bridge.capital.barrier;

/** The four walls around the capital, from the bottom of the world to the sky. Nothing of the game in here: only the geometry. */
public record BarrierBox(double minX, double minZ, double maxX, double maxZ) {
    /** The wall something met. {@link #NONE} is for what was already inside. */
    public enum Side { NORTH, SOUTH, WEST, EAST, NONE }

    /** Where something met the barrier. */
    public record Contact(double x, double y, double z, Side side) {}

    /** How far out something is; zero or less when it is in, the more so the deeper. Out by a corner is measured straight. */
    public double gap(double x, double z) {
        double outX = Math.max(minX - x, x - maxX), outZ = Math.max(minZ - z, z - maxZ);
        return outX > 0 && outZ > 0 ? Math.hypot(outX, outZ) : Math.max(outX, outZ);
    }

    public boolean contains(double x, double z) {
        return gap(x, z) <= 0;
    }

    /** Whether any part of a chunk is in the barrier or up to {@code reach} blocks from it. */
    boolean reachesChunk(int chunkX, int chunkZ, double reach) {
        double x = chunkX * 16.0, z = chunkZ * 16.0;
        return x + 16 >= minX - reach && x <= maxX + reach && z + 16 >= minZ - reach && z <= maxZ + reach;
    }

    /**
     * Where the way from one point to another first meets a wall from the outside. Null when it does not come in from outside,
     * which is also the case of what is only touching a wall with its side.
     */
    Contact crossing(double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        if (contains(fromX, fromZ)) return null;
        double dx = toX - fromX, dz = toZ - fromZ;
        double enter = 0, leave = 1;
        Side side = Side.NONE;
        // Between the two walls of each pair: the last one to be entered is the one that is hit.
        double[][] pairs = {{fromX, dx, minX, maxX}, {fromZ, dz, minZ, maxZ}};
        for (int axis = 0; axis < 2; axis++) {
            double from = pairs[axis][0], step = pairs[axis][1], low = pairs[axis][2], high = pairs[axis][3];
            if (Math.abs(step) < 1.0E-9) {
                if (from < low || from > high) return null;
                continue;
            }
            double first = ((step > 0 ? low : high) - from) / step, last = ((step > 0 ? high : low) - from) / step;
            if (first >= enter) {
                enter = first;
                side = axis == 0 ? step > 0 ? Side.WEST : Side.EAST : step > 0 ? Side.NORTH : Side.SOUTH;
            }
            leave = Math.min(leave, last);
        }
        if (enter > leave || enter > 1 || side == Side.NONE) return null;
        return new Contact(fromX + dx * enter, fromY + (toY - fromY) * enter, fromZ + dz * enter, side);
    }

    /** Where a shot met the barrier on its way from one point to another: on the wall, or where it is if it was fired from the inside. Null if it did not. */
    Contact pierced(double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        Contact crossed = crossing(fromX, fromY, fromZ, toX, toY, toZ);
        return crossed != null || !contains(toX, toZ) ? crossed : new Contact(toX, toY, toZ, Side.NONE);
    }

    /** The closest point of the closest wall. */
    public Contact nearestWall(double x, double y, double z) {
        double inX = Math.clamp(x, minX, maxX), inZ = Math.clamp(z, minZ, maxZ);
        double west = Math.abs(x - minX), east = Math.abs(x - maxX), north = Math.abs(z - minZ), south = Math.abs(z - maxZ);
        if (x < minX || x > maxX) {
            north = south = Double.MAX_VALUE;
            if (x < minX) east = Double.MAX_VALUE;
            else west = Double.MAX_VALUE;
        } else if (z < minZ || z > maxZ) {
            west = east = Double.MAX_VALUE;
        }
        double least = Math.min(Math.min(west, east), Math.min(north, south));
        if (least == west) return new Contact(minX, y, inZ, Side.WEST);
        if (least == east) return new Contact(maxX, y, inZ, Side.EAST);
        if (least == north) return new Contact(inX, y, minZ, Side.NORTH);
        return new Contact(inX, y, maxZ, Side.SOUTH);
    }

    /** Where the show of a touch is drawn: on the wall it came through, on the wall it leans on, or right where it was born. */
    Contact contact(double fromX, double fromY, double fromZ, double toX, double toY, double toZ, double reach) {
        Contact crossed = crossing(fromX, fromY, fromZ, toX, toY, toZ);
        if (crossed != null) return crossed;
        return Math.abs(gap(toX, toZ)) <= reach ? nearestWall(toX, toY, toZ) : new Contact(toX, toY, toZ, Side.NONE);
    }
}
