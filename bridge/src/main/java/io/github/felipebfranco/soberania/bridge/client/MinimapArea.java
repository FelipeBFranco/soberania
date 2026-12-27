package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;
import xaero.hud.minimap.BuiltInHudModules;
import xaero.hud.minimap.module.MinimapSession;

/** The part of the right edge that belongs to Xaero's minimap. */
final class MinimapArea {
    private static final int MARGIN = 4;
    /** The coordinates and the rest written under it. */
    private static final int WRITING = 12;
    private static boolean present = ModList.get().isLoaded("xaerominimap");

    private MinimapArea() {}

    /** The first line free under it, or near the top when it is somewhere else. */
    static int bottom(int width, int height) {
        if (!present) return MARGIN;
        try {
            return Math.max(MARGIN, Xaero.bottom(width, height));
        } catch (RuntimeException | LinkageError e) {
            // Not a published API: a new version may move it.
            present = false;
            SoberaniaBridge.LOG.warn("Could not ask Xaero's Minimap where it is", e);
            return MARGIN;
        }
    }

    private static final class Xaero {
        static int bottom(int width, int height) {
            MinimapSession session = BuiltInHudModules.MINIMAP.getCurrentSession();
            if (session == null || !session.isActive()) return 0;
            double scale = Minecraft.getInstance().getWindow().getGuiScale();
            int top = session.getEffectiveY(height, scale), end = top + session.getHeight(scale);
            boolean atRight = session.getEffectiveX(width, scale) + session.getWidth(scale) > width - LegionPanel.WIDTH;
            return atRight && top < height / 2 ? end + WRITING : 0;
        }
    }
}
