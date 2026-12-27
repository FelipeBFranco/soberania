package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.client.LegionPanel.Cell;
import io.github.felipebfranco.soberania.bridge.network.LegionStatePayload;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Draws the team panel over screenshots with the game closed: the panel's own code and texture, and only the creatures cut out of a
 * screenshot of the legion's screen. {@code gradlew runLegionPanelPreview -Ptelas=folder -Psaida=folder}
 */
public final class LegionPanelPreview {
    /** A creature in the screenshot of the legion's screen: where, and its size in blocks. */
    private record Model(String name, int x, int y, int width, int height, float wide, float tall) {}

    private static final Model ZOMBIE = new Model("Zumbi", 393, 158, 92, 156, 0.6F, 1.95F), COW = new Model("Vaca", 608, 136, 130, 164, 0.9F, 1.4F),
        WITHER = new Model("Wither", 850, 160, 120, 126, 0.9F, 3.5F), IFRIT = new Model("Ifrit", 1392, 520, 114, 224, 0.8F, 2.6F),
        WARDEN = new Model("Warden", 278, 632, 74, 86, 0.9F, 2.9F), SKELETON = new Model("Esqueleto", 590, 530, 66, 84, 0.6F, 1.99F),
        GOLEM = new Model("Golem", 684, 528, 88, 88, 1.4F, 2.7F), GUARA = new Model("Guará-lua", 268, 528, 88, 88, 1.1F, 1.3F),
        BEE = new Model("Abelha", 58, 534, 92, 80, 0.7F, 0.6F), SPIDER = new Model("Aranha", 162, 550, 92, 64, 1.4F, 0.9F);

    private static final byte EMPTY = LegionStatePayload.EMPTY, INSIDE = LegionStatePayload.INSIDE, OUT = LegionStatePayload.OUT, RESTING = LegionStatePayload.RESTING, LOCKED = LegionStatePayload.LOCKED;

    /** What Xaero's minimap takes of a window 1120 tall, in its automatic size. */
    private static final int MAP = 304;

    private static BufferedImage texture, book, font;

    private record Slot(Model model, Cell cell) {}

    private static Slot slot(Model model, byte state, float life, int seconds, int rest) {
        return new Slot(model, new Cell(model != null, state, life, seconds * 20, rest * 20));
    }

    private static final List<Slot> TEAM = List.of(slot(ZOMBIE, OUT, 0.8F, 0, 60), slot(COW, INSIDE, 1, 0, 60), slot(WITHER, OUT, 0.42F, 0, 240),
        slot(WARDEN, RESTING, 0, 55, 180), slot(SKELETON, LOCKED, 0, 59 * 60, 0), slot(IFRIT, OUT, 0.18F, 0, 240), slot(GOLEM, INSIDE, 0.6F, 0, 120),
        slot(GUARA, OUT, 1, 0, 60), slot(BEE, RESTING, 0, 12 * 60, 1500), slot(SPIDER, LOCKED, 0, 65 * 60, 0));

    private static List<Slot> team(int slots, int filled) {
        List<Slot> all = new java.util.ArrayList<>(TEAM.subList(0, filled));
        while (all.size() < slots) all.add(slot(null, EMPTY, 1, 0, 0));
        return all;
    }

    private record Brush(Graphics2D g, List<Slot> team) implements LegionPanel.Canvas {
        @Override
        public void sprite(int u, int v, int width, int height, int x, int y, int color) {
            g.drawImage(painted(texture.getSubimage(u, v, width, height), color), x, y, null);
        }

        @Override
        public void fill(int x0, int y0, int x1, int y1, int color) {
            g.setColor(new Color(color, true));
            if (x1 > x0 && y1 > y0) g.fillRect(x0, y0, x1 - x0, y1 - y0);
        }

        /** The same framing as ShadowPortraits.drawBust. */
        @Override
        public void portrait(int slot, int x0, int y0, int x1, int y1, int cutAt, int color) {
            Model model = team.get(slot).model();
            if (cutAt <= x0) return;
            Shape before = g.getClip();
            g.clip(new Rectangle(x0, y0, Math.min(x1, cutAt) - x0, y1 - y0));
            float side = Math.max(Math.max(0.5F, model.wide() * 1.35F), model.tall() * 0.45F);
            float scale = Math.max(x1 - x0, y1 - y0) / side, over = model.tall() * 1.05F * scale - (y1 - y0);
            float feet = over > 0 ? y1 + over : y1 - (y1 - y0) * 0.06F, tall = model.tall() * scale * 1.02F, wide = tall * model.width() / model.height();
            BufferedImage cut = book.getSubimage(model.x(), model.y(), model.width(), model.height());
            BufferedImage lit = new BufferedImage(cut.getWidth(), cut.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < cut.getHeight(); y++) {
                for (int x = 0; x < cut.getWidth(); x++) {
                    int c = cut.getRGB(x, y);
                    boolean behind = near(c, 0x0A0810, 9) || near(c, 0x24163D, 9) || near(c, 0x050408, 7);
                    if (!behind) lit.setRGB(x, y, 0xFF000000 | light(c >> 16, color >> 16) << 16 | light(c >> 8, color >> 8) << 8 | light(c, color));
                }
            }
            float middle = (x0 + x1) / 2F;
            g.drawImage(lit, new java.awt.geom.AffineTransform(wide / model.width(), 0, 0, tall / model.height(), middle - wide / 2, feet - tall), null);
            g.setClip(before);
        }

        private static int light(int part, int by) {
            return Math.min(255, Math.round((part & 255) * (by & 255) * 1.35F / 255));
        }

        @Override
        public void name(int slot, int x, int y, float strength) {
            String name = team.get(slot).model().name();
            int left = x - width(name) - 7, alpha = Math.round(strength * 255);
            fill(left, y - 6, x, y + 6, alpha * 0xE0 / 255 << 24 | 0x100D17);
            fill(left, y - 6, left + 1, y + 6, alpha << 24 | 0xFFC84A);
            write(name, left + 4, y - 4, alpha << 24 | 0xF1EBFF);
        }

        private void write(String text, int x, int y, int color) {
            for (char letter : text.toCharArray()) {
                if (letter > 127) letter = 'a';
                if (letter != ' ') g.drawImage(painted(font.getSubimage(letter % 16 * 8, letter / 16 * 8, 8, 8), color), x, y, null);
                x += advance(letter);
            }
        }

        private static int width(String text) {
            return text.chars().map(letter -> advance((char) Math.min(letter, 127))).sum();
        }

        private static int advance(char letter) {
            if (letter == ' ') return 4;
            for (int x = 7; x >= 0; x--) for (int y = 0; y < 8; y++) if (font.getRGB(letter % 16 * 8 + x, letter / 16 * 8 + y) >>> 24 != 0) return x + 2;
            return 4;
        }
    }

    private static boolean near(int a, int b, int by) {
        return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) <= by && Math.abs((a >> 8 & 255) - (b >> 8 & 255)) <= by && Math.abs((a & 255) - (b & 255)) <= by;
    }

    private static BufferedImage painted(BufferedImage image, int color) {
        BufferedImage out = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int c = image.getRGB(x, y);
                out.setRGB(x, y, (c >>> 24) * (color >>> 24) / 255 << 24 | (c >> 16 & 255) * (color >> 16 & 255) / 255 << 16 | (c >> 8 & 255) * (color >> 8 & 255) / 255 << 8 | (c & 255) * (color & 255) / 255);
            }
        }
        return out;
    }

    /** @param moment how long ago the last thing happened, in milliseconds */
    private static void panel(Graphics2D screen, int width, int height, int scale, List<Slot> team, int chosen, long moment, boolean shut, int from, int right, int middle, int to) {
        Graphics2D g = (Graphics2D) screen.create();
        g.scale(scale, scale);
        boolean[] filled = new boolean[team.size()];
        Cell[] cells = team.stream().map(Slot::cell).toArray(Cell[]::new);
        for (int i = 0; i < filled.length; i++) filled[i] = cells[i].filled();
        LegionLayout layout = LegionLayout.fit(right, middle, from, to, filled, chosen);
        LegionPanel panel = new LegionPanel();
        // The first times only bring it to where it would be by then.
        Graphics2D nowhere = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        int other = moment < 0 ? (chosen + 1) % team.size() : chosen;
        long start = 100_000, end = start + Math.abs(moment) + 1000;
        for (long now = start; now < start + 1000; now += 50) panel.draw(new Brush(nowhere, team), layout, cells, other, now, shut);
        panel.stir(start + 1000);
        for (long now = start + 1000; now < end; now += 50) panel.draw(new Brush(nowhere, team), layout, cells, chosen, now, shut);
        panel.draw(new Brush(g, team), layout, cells, chosen, end, shut);
    }

    private static void box(Graphics2D g, int scale, String what, int x, int y, int width, int height) {
        g.setComposite(AlphaComposite.SrcOver);
        g.setColor(new Color(0x50FFFFFF, true));
        g.fillRect(x * scale, y * scale, width * scale, height * scale);
        g.setColor(new Color(0xB0FFFFFF, true));
        g.drawRect(x * scale, y * scale, width * scale - 1, height * scale - 1);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11 + 2 * scale));
        g.setColor(Color.BLACK);
        g.drawString(what, x * scale + 6, y * scale + 14 + 2 * scale);
    }

    /** Everything else that lives on the screen. */
    private static void neighbours(Graphics2D g, int width, int height, int scale, int map) {
        box(g, scale, "estado do Tensura", 0, 0, 69, 67);
        box(g, scale, "habilidades", 0, height / 2 - 20, 41, 104);
        box(g, scale, "chat", 0, height - 130, Math.min(width / 2 - 125, 320), 90);
        box(g, scale, "barra de itens", width / 2 - 120, height - 52, 240, 52);
        box(g, scale, "minimapa", width - map, 0, map, map);
    }

    public static void main(String[] args) throws IOException {
        File shots = new File(args[0]), out = new File(args[1]);
        texture = ImageIO.read(LegionPanelPreview.class.getResource("/assets/soberania_bridge/textures/gui/legiao_lateral.png"));
        font = ImageIO.read(new File(args[2]));
        book = ImageIO.read(new File(shots, "tela-3.png"));
        out.mkdirs();

        // The states, large.
        int scale = 10;
        BufferedImage sheet = new BufferedImage(210 * scale, 128 * scale, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(new Color(0x55704A));
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        panel(g, 40, 128, scale, team(5, 5), 0, 3000, false, 0, 40, 64, 128);
        panel(g, 100, 128, scale, team(5, 5), 2, -400, false, 0, 115, 64, 128);
        panel(g, 100, 128, scale, team(5, 3), 1, 3000, false, 0, 155, 64, 128);
        panel(g, 100, 128, scale, team(5, 5), 0, 20000, false, 0, 180, 64, 128);
        panel(g, 100, 128, scale, team(10, 4), 2, 20000, false, 0, 205, 64, 128);
        ImageIO.write(sheet, "png", new File(out, "estados.png"));

        // Whole screens.
        for (int zoom = 1; zoom <= 4; zoom++) {
            for (int slots : new int[] {5, 7, 10}) {
                BufferedImage screen = copy(ImageIO.read(new File(shots, "cap-chegada.png")));
                g = screen.createGraphics();
                int width = screen.getWidth() / zoom, height = screen.getHeight() / zoom, map = MAP / zoom;
                neighbours(g, width, height, zoom, map);
                panel(g, width, height, zoom, team(slots, slots), 0, 3000, false, map + 12, width, height / 2, height);
                ImageIO.write(screen, "png", new File(out, "escala-" + zoom + "-espacos-" + slots + ".png"));
            }
        }
        String[] moments = {"aberta", "recolhida", "ao-lado-da-analise"};
        for (int i = 0; i < 3; i++) {
            BufferedImage screen = copy(ImageIO.read(new File(shots, "cap-chegada.png")));
            g = screen.createGraphics();
            int width = screen.getWidth() / 4, height = screen.getHeight() / 4;
            if (i == 2) box(g, 4, "análise do Tensura", width - 95, height / 2 - 78, 95, 156);
            panel(g, width, height, 4, team(5, 5), 2, i == 0 ? -500 : 20000, i == 2, i == 2 ? height / 2 - 78 : MAP / 4 + 12, i == 2 ? width - 95 : width, height / 2, i == 2 ? height / 2 + 78 : height);
            ImageIO.write(screen, "png", new File(out, "tela-" + moments[i] + ".png"));
        }

        BufferedImage ten = copy(ImageIO.read(new File(shots, "cap-chegada.png")));
        panel(ten.createGraphics(), 450, 280, 4, team(10, 10), 0, 3000, false, MAP / 4 + 12, 450, 140, 280);
        ImageIO.write(ten, "png", new File(out, "tela-10-espacos.png"));

        // Before and after, side by side.
        BufferedImage before = ImageIO.read(new File(shots, "dom-todas.png")), after = copy(before);
        g = after.createGraphics();
        // The old one goes away under the ground and the sky beside it.
        g.drawImage(before.getSubimage(368, 350, 200, 415), 172, 350, null);
        List<Slot> same = List.of(slot(ZOMBIE, OUT, 1, 0, 60), slot(COW, OUT, 1, 0, 60), slot(WITHER, OUT, 1, 0, 240), slot(SKELETON, OUT, 1, 0, 60), slot(null, EMPTY, 1, 0, 0));
        panel(g, 450, 280, 4, same, 0, 3000, false, MAP / 4 + 12, 450, 140, 280);
        BufferedImage both = new BufferedImage(before.getWidth() * 2 + 20, before.getHeight(), BufferedImage.TYPE_INT_RGB);
        g = both.createGraphics();
        g.drawImage(before, 0, 0, null);
        g.drawImage(after, before.getWidth() + 20, 0, null);
        ImageIO.write(both, "png", new File(out, "antes-e-depois.png"));
    }

    private static BufferedImage copy(BufferedImage image) {
        BufferedImage copy = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        copy.createGraphics().drawImage(image, 0, 0, null);
        return copy;
    }
}
