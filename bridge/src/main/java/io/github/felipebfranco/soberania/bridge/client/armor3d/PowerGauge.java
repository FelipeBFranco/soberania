package io.github.felipebfranco.soberania.bridge.client.armor3d;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * How full the armor is: a thin bar right under the crosshair and the game's own mark of the next blow, where no other panel of the pack
 * lives. It leaves by itself when nothing happens.
 */
final class PowerGauge {
    private static final int WIDTH = 32, HEIGHT = 3, DOWN = 17;
    private static final int STAYS = 4000, FADES = 600;
    /** Frame, dark, full and highlight of each metal. */
    private static final int[][] COLORS = {{0x8A6A2C, 0x1B1D25, 0xD64C14, 0xFFC860}, {0x98A0C8, 0x180C35, 0x34ACE2, 0xECFFFF}, {0xE0A52F, 0x3A2A10, 0xF6C94F, 0xFFFCE2}};

    private PowerGauge() {}

    static void draw(GuiGraphics graphics, DeltaTracker delta) {
        int metal = ClientMetalPowers.metal();
        Minecraft minecraft = Minecraft.getInstance();
        if (metal < 0 || !BridgeConfig.METAL_GAUGE.get() || minecraft.player == null || minecraft.player.isSpectator() || !minecraft.options.getCameraType().isFirstPerson()
            || minecraft.getDebugOverlay().showDebugScreen()) return;
        float left = ClientMetalPowers.left(), charge = ClientMetalPowers.charge();
        long now = Util.getMillis(), still = now - ClientMetalPowers.movedAt();
        float shown = left > 0 ? 1 : 1 - Mth.clamp((still - STAYS) / (float) FADES, 0, 1);
        // What has next to no strength is drawn as if it had all of it.
        if (shown < 0.05F || left <= 0 && charge <= 0) return;
        int alpha = Math.round(shown * 230) << 24;
        int[] colors = COLORS[metal];
        int x = (graphics.guiWidth() - WIDTH) / 2, y = graphics.guiHeight() / 2 + DOWN;
        graphics.fill(x - 1, y - 1, x + WIDTH + 1, y, alpha | colors[0]);
        graphics.fill(x - 1, y + HEIGHT, x + WIDTH + 1, y + HEIGHT + 1, alpha | colors[0]);
        graphics.fill(x - 2, y, x - 1, y + HEIGHT, alpha | colors[0]);
        graphics.fill(x + WIDTH + 1, y, x + WIDTH + 2, y + HEIGHT, alpha | colors[0]);
        graphics.fill(x - 1, y, x + WIDTH + 1, y + HEIGHT, alpha | colors[1]);
        int full = Math.round((left > 0 ? left : charge) * WIDTH);
        if (full <= 0) return;
        boolean blink = left > 0 && now / 120 % 2 == 0;
        graphics.fill(x, y, x + full, y + HEIGHT, alpha | (blink ? colors[3] : colors[2]));
        graphics.fill(x, y, x + full, y + 1, alpha | colors[3]);
        // Quarters, like the marks of a gauge.
        for (int i = 1; i < 4; i++) graphics.fill(x + i * WIDTH / 4, y + 1, x + i * WIDTH / 4 + 1, y + HEIGHT, alpha / 2 & 0xFF000000 | colors[1]);
    }
}
