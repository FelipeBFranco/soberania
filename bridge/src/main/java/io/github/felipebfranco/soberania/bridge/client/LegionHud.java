package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.network.LegionPayload.Creature;
import io.github.felipebfranco.soberania.bridge.network.LegionStatePayload;
import io.github.felipebfranco.soberania.bridge.shadow.ShadowRules;
import io.github.manasmods.tensura.client.TensuraKeybinds;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** The team at the side of the screen: who is in each slot, how much life is left, and who is coming back. */
final class LegionHud {
    /** Tensura draws its three skills against the left edge, at the same height. */
    private static final int BESIDE_SKILLS = 44;
    private static final int MARGIN = 3;
    private static final int WIDTH = 46;
    private static final int TALLEST_ROW = 20, SHORTEST_ROW = 12;
    /** Left free above and below, for the bars of life at the top and for the chat. */
    private static final int KEEP_FREE = 48;

    private LegionHud() {}

    static void draw(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        int slots = ClientLegion.size();
        if (slots == 0 || minecraft.player == null || minecraft.player.isSpectator() || !BridgeConfig.SHADOW_HUD.get()
            || minecraft.screen instanceof LegionScreen || minecraft.getDebugOverlay().showDebugScreen()) return;
        boolean right = BridgeConfig.SHADOW_HUD_RIGHT.get();
        // While the mode is being changed, the names of the modes open over this place.
        if (!right && (TensuraKeybinds.NEXT_ABILITY_MODE.isDown() || TensuraKeybinds.PREVIOUS_ABILITY_MODE.isDown())) return;

        ShadowPortraits.newFrame();
        int row = Mth.clamp((graphics.guiHeight() - 2 * KEEP_FREE) / slots, SHORTEST_ROW, TALLEST_ROW);
        int x = right ? graphics.guiWidth() - WIDTH - MARGIN : BESIDE_SKILLS;
        int y = Math.max(2, (graphics.guiHeight() - row * slots) / 2);
        for (int i = 0; i < slots; i++) drawRow(graphics, minecraft, i, x, y + i * row, row - 1);
    }

    private static void drawRow(GuiGraphics graphics, Minecraft minecraft, int slot, int x, int y, int height) {
        Creature creature = ClientLegion.in(slot);
        LegionStatePayload.Place place = ClientLegion.place(slot);
        boolean chosen = slot == ClientLegion.chosen();
        boolean out = place.state() == LegionStatePayload.OUT;
        int wait = ClientLegion.waitOf(slot);

        graphics.fill(x, y, x + WIDTH, y + height, creature == null ? 0x40100D17 : out ? 0xB024163D : 0x90100D17);
        graphics.fill(x, y, x + (chosen ? 2 : 1), y + height, chosen ? LegionScreen.GOLD : out ? LegionScreen.VIOLET : 0xFF3A3050);
        if (creature == null) {
            graphics.drawString(minecraft.font, String.valueOf((slot + 1) % 10), x + 5, y + (height - 7) / 2, 0x80A79BBF, false);
            return;
        }
        ShadowPortraits.draw(graphics, creature, x + 3, y, x + 3 + height, y + height, 25, wait > 0 ? 0.15F : out ? 1 : 0.55F);

        int left = x + height + 5, bar = x + WIDTH - 3 - left;
        if (wait > 0) {
            boolean locked = place.state() == LegionStatePayload.LOCKED;
            LegionScreen.drawFitted(graphics, ShadowRules.clock(wait), left, y + (height - 7) / 2, bar, locked ? LegionScreen.RED : LegionScreen.PALE);
            return;
        }
        int middle = y + height / 2 - 1;
        graphics.fill(left, middle, left + bar, middle + 3, 0xFF000000);
        graphics.fill(left, middle, left + Math.max(1, Math.round(bar * place.life())), middle + 3, LegionScreen.lifeColor(place.life()));
    }
}
