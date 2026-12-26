package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.network.LegionStatePayload;
import io.github.felipebfranco.soberania.bridge.shadow.ShadowRules;

import java.util.Arrays;

/**
 * The team at the edge of the screen. While nothing happens only its spine shows: a mark and the life of each one. When something does, it
 * opens and shows their faces. Draws through a {@link Canvas}, so that what is seen without the game is what the game shows.
 */
final class LegionPanel {
    /** The spine that is always there, and the niche of the portrait that opens beside it. */
    static final int SPINE = 13, NICHE = 20, WIDTH = SPINE + NICHE;
    /** How long it stays open after the last thing that happened. */
    static final int QUIET = 7000;
    private static final int OPENING = 180, FLASH = 420, NAME = 1800;

    private static final int GOLD = 0xFFFFC84A, PALE = 0xFFD8CFEA, GREY = 0xFF8F84A8, RED = 0xFFFF8A7A;

    /** As they come in the texture. The last one is wider. */
    private static final String LETTERS = "0123456789shm";

    /** What it needs to draw with. Colors are ARGB. */
    interface Canvas {
        /** A piece of the texture, painted with the color. */
        void sprite(int u, int v, int width, int height, int x, int y, int color);

        void fill(int x0, int y0, int x1, int y1, int color);

        /** The creature of a slot inside the box, in this light, seen only where the piece is not cut. */
        void portrait(int slot, int x0, int y0, int x1, int y1, int cutAt, int color);

        /** The name of the creature of a slot, ending at x, if it fits. */
        void name(int slot, int x, int y, float strength);
    }

    /**
     * @param away ticks until it can come again
     * @param rest how long this creature takes to come back, or 0 when it is not known
     */
    record Cell(boolean filled, byte state, float life, int away, int rest) {}

    private static final class Moves {
        byte state = -1;
        float life = -1, lost;
        long changedAt = Long.MIN_VALUE / 2;
    }

    private Moves[] moves = new Moves[0];
    private int chosen = -1;
    private long chosenAt = Long.MIN_VALUE / 2, stirredAt = Long.MIN_VALUE / 2, last;
    private float open;
    private int right = Integer.MIN_VALUE;
    private float arrived = 1;

    /** Something happened that is worth looking at. */
    void stir(long now) {
        stirredAt = now;
    }

    float openness() {
        return open;
    }

    /** @param shut there is no room beside the spine now */
    void draw(Canvas canvas, LegionLayout layout, Cell[] cells, int picked, long now, boolean shut) {
        watch(cells, picked, layout.right(), now, shut);
        int slide = Math.round((1 - ease(open)) * NICHE) + Math.round((1 - ease(arrived)) * SPINE);
        int x = layout.right() - WIDTH + slide, cut = layout.right();
        int tint = Math.round((0.72F + 0.28F * ease(open)) * 255) << 24 | 0xFFFFFF;
        boolean opened = slide < NICHE;

        cutSprite(canvas, 0, 0, WIDTH, LegionLayout.CREST, x, layout.top() - LegionLayout.CREST, cut, tint);
        for (int y = layout.top(); y < layout.bottom(); y += 8) {
            cutSprite(canvas, 0, 12, WIDTH, Math.min(8, layout.bottom() - y), x, y, cut, tint);
        }
        cutSprite(canvas, 0, 8, WIDTH, LegionLayout.FOOT, x, layout.bottom(), cut, tint);

        for (int i = 0; i < cells.length; i++) if (opened && cells[i].filled()) drawNiche(canvas, layout, cells[i], i, x + SPINE, cut, now);
        for (int i = 0; i < cells.length; i++) drawSpine(canvas, layout, cells[i], i, x, tint);
        if (opened && picked >= 0 && picked < cells.length && cells[picked].filled()) drawChoice(canvas, layout, picked, x, cut);
        long shown = now - chosenAt;
        if (!shut && shown < NAME && picked >= 0 && picked < cells.length && cells[picked].filled()) {
            canvas.name(picked, x - 1, layout.y()[picked] + layout.rows()[picked] / 2, Math.min(1, Math.min(shown / 120F, (NAME - shown) / 300F)));
        }
    }

    private void watch(Cell[] cells, int picked, int edge, long now, boolean shut) {
        float passed = Math.clamp(now - last, 0, 100);
        last = now;
        if (moves.length != cells.length) {
            moves = new Moves[cells.length];
            Arrays.setAll(moves, i -> new Moves());
            stir(now);
        }
        for (int i = 0; i < cells.length; i++) {
            Moves move = moves[i];
            Cell cell = cells[i];
            if (move.state != cell.state()) {
                if (move.state >= 0) move.changedAt = now;
                move.state = cell.state();
                move.life = cell.life();
                move.lost = cell.life();
                stir(now);
            }
            // Healing goes unnoticed. A wound stays marked for a moment.
            if (cell.life() < move.life - 0.002F) stir(now);
            move.life = cell.life();
            move.lost = Math.max(cell.life(), move.lost - passed / 1400F);
        }
        if (picked != chosen) {
            if (chosen >= 0) chosenAt = now;
            chosen = picked;
            stir(now);
        }
        if (right != edge) {
            // It does not run across the screen: it comes out of the new place.
            if (right != Integer.MIN_VALUE) {
                arrived = 0;
                open = 0;
            }
            right = edge;
        }
        arrived = Math.min(1, arrived + passed / OPENING);
        boolean wanted = !shut && now - stirredAt < QUIET;
        open = Math.clamp(open + (wanted ? passed : -passed) / OPENING, 0, 1);
    }

    private void drawNiche(Canvas canvas, LegionLayout layout, Cell cell, int slot, int x, int cut, long now) {
        int y = layout.y()[slot], tall = layout.rows()[slot], well = switch (cell.state()) {
            case LegionStatePayload.OUT -> 0;
            case LegionStatePayload.RESTING -> 2;
            case LegionStatePayload.LOCKED -> 3;
            default -> 1;
        };
        cutSprite(canvas, well * NICHE, 22 + LegionLayout.TALLEST - tall, NICHE, tall, x, y, cut, -1);
        float fresh = 1 - Math.clamp((now - moves[slot].changedAt) / (float) FLASH, 0, 1);
        boolean out = cell.state() == LegionStatePayload.OUT, waiting = cell.away() > 0;
        // Coming out, it rises from the bottom of its own niche.
        int rise = out ? Math.round(fresh * fresh * tall) : 0;
        canvas.portrait(slot, x + 1, y + rise, x + NICHE, y + tall - 1 + rise, cut, waiting ? 0xFF1C1628 : out ? -1 : 0xFFC2AEE6);
        canvas.fill(Math.min(cut, x), y + tall - 1, Math.min(cut, x + NICHE), y + tall, 0xFF06040B);
        if (waiting) {
            boolean locked = cell.state() == LegionStatePayload.LOCKED;
            boolean big = tall >= 19;
            if (big) cutSprite(canvas, locked ? 72 : 82, 0, 9, 11, x + 6, y + 1, cut, -1);
            drawTime(canvas, shortClock(cell.away()), x + 1 + NICHE / 2, y + (big ? tall - 8 : (tall - 7) / 2), cut, locked ? RED : PALE);
        } else if (tall >= 14) {
            drawTime(canvas, String.valueOf(slot + 1), x + 4 + (slot > 8 ? 2 : 0), y, cut, slot == chosen ? GOLD : GREY);
        }
        if (fresh > 0) {
            int glow = Math.round(fresh * fresh * 190) << 24 | (out ? 0xD9B8FF : waiting ? 0xFF6B6B : 0x8A62D6);
            canvas.fill(Math.min(cut, x + 1), y, Math.min(cut, x + NICHE), y + tall - 1, glow);
        }
    }

    private void drawSpine(Canvas canvas, LegionLayout layout, Cell cell, int slot, int x, int tint) {
        int y = layout.y()[slot], tall = layout.rows()[slot], middle = y + (tall - 1) / 2;
        boolean picked = slot == chosen;
        if (!cell.filled()) {
            if (picked) canvas.sprite(46, 0, 9, 9, x, middle - 4, tint);
            else canvas.sprite(64, 10, 7, 7, x + 1, middle - 3, tint);
            return;
        }
        // The bar of life, from the bottom up. While it rests, how much of the rest is over.
        int top = y + 1, bottom = y + tall - 2, whole = bottom - top;
        boolean waiting = cell.away() > 0;
        canvas.fill(x + 9, top - 1, x + 12, bottom + 1, faded(0xFF06040B, tint));
        canvas.fill(x + 10, top, x + 12, bottom, faded(0xFF221A33, tint));
        float part = waiting ? cell.rest() > 0 ? 1 - Math.min(1, cell.away() / (float) cell.rest()) : 0 : Math.clamp(cell.life(), 0, 1);
        int full = part <= 0 ? 0 : Math.max(1, Math.round(whole * part));
        int lost = waiting ? 0 : Math.round(whole * Math.clamp(moves[slot].lost, 0, 1));
        if (lost > full) canvas.fill(x + 10, bottom - lost, x + 12, bottom - full, faded(0xFFF1EBFF, tint));
        int color = waiting ? 0xFF6E6388 : lifeColor(part);
        if (cell.state() == LegionStatePayload.INSIDE) color = darker(color, 0.62F);
        canvas.fill(x + 10, bottom - full, x + 11, bottom, faded(color, tint));
        canvas.fill(x + 11, bottom - full, x + 12, bottom, faded(darker(color, 0.7F), tint));

        canvas.sprite(picked ? 46 : 36, 0, 9, 9, x, middle - 4, tint);
        int mark = switch (cell.state()) {
            case LegionStatePayload.OUT -> 36;
            case LegionStatePayload.RESTING -> 50;
            case LegionStatePayload.LOCKED -> 57;
            default -> 43;
        };
        canvas.sprite(mark, 10, 7, 7, x + 1, middle - 3, tint);
    }

    /** Gold is only for the chosen one. */
    private static void drawChoice(Canvas canvas, LegionLayout layout, int slot, int x, int cut) {
        int x0 = x + SPINE - 1, y0 = layout.y()[slot] - 1, y1 = y0 + layout.rows()[slot] + 1;
        if (x0 >= cut) return;
        canvas.fill(x0, y0, cut, y0 + 1, GOLD);
        canvas.fill(x0, y1 - 1, cut, y1, 0xFFB87F22);
        canvas.fill(x0, y0, x0 + 1, y1, GOLD);
        canvas.fill(x0, y0, Math.min(cut, x0 + 3), y0 + 1, 0xFFFFF0B0);
        canvas.fill(x0, y0, x0 + 1, y0 + 3, 0xFFFFF0B0);
    }

    static int lifeColor(float life) {
        return life > 0.5F ? 0xFF6BD86B : life > 0.25F ? 0xFFE8B23A : 0xFFE04B4B;
    }

    /** At most four letters: 45s, 12m, 1h05. */
    static String shortClock(int ticks) {
        return ShadowRules.clock(ticks).replace("min", "m").replace(" ", "");
    }

    private static void drawTime(Canvas canvas, String text, int middle, int y, int cut, int color) {
        int x = middle - (text.length() * 4 + (text.endsWith("m") ? 3 : 1)) / 2;
        for (int i = 0; i < text.length(); i++) {
            int letter = LETTERS.indexOf(text.charAt(i));
            if (letter >= 0) cutSprite(canvas, letter * 5, 44, letter == LETTERS.length() - 1 ? 7 : 5, 7, x + i * 4, y, cut, color);
        }
    }

    private static void cutSprite(Canvas canvas, int u, int v, int width, int height, int x, int y, int cut, int color) {
        int seen = Math.min(width, cut - x);
        if (seen > 0 && height > 0) canvas.sprite(u, v, seen, height, x, y, color);
    }

    private static float ease(float t) {
        return 1 - (1 - t) * (1 - t);
    }

    private static int faded(int color, int tint) {
        return color & 0xFFFFFF | tint & 0xFF000000;
    }

    private static int darker(int color, float by) {
        return color & 0xFF000000 | Math.round((color >> 16 & 255) * by) << 16 | Math.round((color >> 8 & 255) * by) << 8 | Math.round((color & 255) * by);
    }
}
