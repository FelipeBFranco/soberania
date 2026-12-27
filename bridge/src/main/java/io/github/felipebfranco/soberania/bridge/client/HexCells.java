package io.github.felipebfranco.soberania.bridge.client;

/** The honeycomb the barrier is made of, laid on a wall. Flat-sided cells, always in the same places. Nothing of the game in here. */
final class HexCells {
    /** From the middle of a cell to a corner. */
    static final double SIZE = 0.6;
    private static final double ACROSS = SIZE * Math.sqrt(3), UP = SIZE * 1.5;
    /** The corners of a cell of size one, going around. */
    static final double[][] CORNERS = new double[6][2];

    static {
        for (int i = 0; i < 6; i++) {
            double angle = Math.toRadians(60 * i + 30);
            CORNERS[i][0] = Math.cos(angle);
            CORNERS[i][1] = Math.sin(angle);
        }
    }

    interface Cell {
        /** @param distance from the middle of the cell to the point asked about */
        void at(double u, double v, double distance, int row, int column);
    }

    private HexCells() {}

    /** Every cell whose middle is up to {@code radius} from a point of the wall. */
    static void around(double u, double v, double radius, Cell cell) {
        int lowest = (int) Math.ceil((v - radius) / UP), highest = (int) Math.floor((v + radius) / UP);
        for (int row = lowest; row <= highest; row++) {
            double shift = Math.floorMod(row, 2) * ACROSS / 2, height = row * UP;
            int first = (int) Math.ceil((u - radius - shift) / ACROSS), last = (int) Math.floor((u + radius - shift) / ACROSS);
            for (int column = first; column <= last; column++) {
                double along = column * ACROSS + shift, distance = Math.hypot(along - u, height - v);
                if (distance <= radius) cell.at(along, height, distance, row, column);
            }
        }
    }

    /** How far the wave of a creature goes: always past its own ends. */
    static double radius(double span) {
        return Math.clamp(1.6 + span * 1.05, 3, 26);
    }

    /** How much bigger than at rest the cells of a wave are, so that there are never too many. */
    static double scale(double radius) {
        return Math.max(1, radius / 7);
    }

    /** How lit a cell is while a wave spreads: a crest that runs outwards with a tail behind it, and dies on the way. From 0 to 1. */
    static float wave(double distance, double age, double lasts, double radius) {
        if (age < 0 || age >= lasts || distance >= radius) return 0;
        double crest = radius * 1.3 * age / lasts, behind = crest - distance;
        double shape = behind < 0 ? Math.max(0, 1 + behind / 0.7) : Math.max(0, 1 - behind / 3.2);
        return (float) (shape * (1 - distance / radius) * (1 - age / lasts * 0.6));
    }
}
