package io.github.felipebfranco.soberania.bridge.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.LegionPanel.Cell;
import io.github.felipebfranco.soberania.bridge.mixin.OverlayHandlerAccessor;
import io.github.felipebfranco.soberania.bridge.network.LegionPayload.Creature;
import io.github.felipebfranco.soberania.bridge.network.LegionStatePayload;
import io.github.manasmods.tensura.client.screen.widgets.OverlayElement;
import io.github.manasmods.tensura.handler.client.OverlayHandler;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/** Puts the {@link LegionPanel} on the screen, out of the way of everything else that lives there. */
final class LegionHud {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "textures/gui/legiao_lateral.png");
    private static final int TEXTURE_WIDTH = 96, TEXTURE_HEIGHT = 64;
    /** The hotbar with the hand and the attack mark beside it, from the middle of the screen; and how high the bars over it go. */
    private static final int HALF_HOTBAR = 120, BARS = 52;
    /** The game writes its subtitles in this corner. */
    private static final int SUBTITLES = 76;
    /** The analysis comes and goes with what is in the crosshair. The panel does not run after it. */
    private static final int ANALYSIS_LINGERS = 1500;

    private static final LegionPanel PANEL = new LegionPanel();
    private static long analysedAt = Long.MIN_VALUE / 2;

    private LegionHud() {}

    /** The player is in a fight. */
    static void stir() {
        PANEL.stir(Util.getMillis());
    }

    static void draw(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        int slots = ClientLegion.size();
        if (slots == 0 || minecraft.player == null || minecraft.player.isSpectator() || !BridgeConfig.SHADOW_HUD.get()
            || minecraft.screen instanceof LegionScreen || minecraft.getDebugOverlay().showDebugScreen()) return;
        if (minecraft.player.hurtTime > 0) stir();

        Cell[] cells = new Cell[slots];
        boolean[] filled = new boolean[slots];
        for (int i = 0; i < slots; i++) {
            Creature creature = ClientLegion.in(i);
            LegionStatePayload.Place place = ClientLegion.place(i);
            filled[i] = creature != null;
            cells[i] = new Cell(filled[i], place.state(), place.life(), ClientLegion.waitOf(i), creature == null || place.state() == LegionStatePayload.LOCKED ? 0 : creature.restTicks());
        }
        long now = Util.getMillis();
        int width = graphics.guiWidth(), height = graphics.guiHeight(), chosen = ClientLegion.chosen();
        int to = minecraft.options.showSubtitles().get() ? height - SUBTITLES : height;
        int from = Math.max(Math.max(MinimapArea.bottom(width, height), effects(minecraft.player)), scoreboard(minecraft, height));
        LegionLayout layout = LegionLayout.fit(width, height / 2, from, to, filled, chosen);

        OverlayElement analysis = OverlayHandler.ANALYSIS_LAYER;
        if (OverlayHandlerAccessor.soberania$getAnalysisOpacity() > 0) analysedAt = now;
        boolean beside = now - analysedAt < ANALYSIS_LINGERS && analysis.getPosX() + analysis.getWidth() > width - LegionPanel.WIDTH && analysis.getPosX() > width / 2F
            && analysis.getPosY() + analysis.getHeight() > layout.top() - LegionLayout.CREST && analysis.getPosY() < layout.bottom();
        // Its spine leans on the analysis, as one more strip of it.
        if (beside) layout = LegionLayout.fit((int) analysis.getPosX(), (int) (analysis.getPosY() + analysis.getHeight() / 2), (int) analysis.getPosY(),
            Math.min(height, (int) (analysis.getPosY() + analysis.getHeight())), filled, chosen);

        ShadowPortraits.newFrame();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        PANEL.draw(new Screen(graphics, minecraft.font), layout, cells, chosen, now, beside);
        graphics.setColor(1, 1, 1, 1);
    }

    /** The first line under the icons of the effects, that come in one row for the good and another for the bad. */
    private static int effects(LocalPlayer player) {
        int under = 0;
        for (MobEffectInstance effect : player.getActiveEffects()) if (effect.showIcon()) under = Math.max(under, effect.getEffect().value().isBeneficial() ? 27 : 53);
        return under;
    }

    /** The first line under the scoreboard, that the game also writes halfway down this edge. */
    private static int scoreboard(Minecraft minecraft, int height) {
        Scoreboard scoreboard = minecraft.player.connection.scoreboard();
        PlayerTeam team = scoreboard.getPlayersTeam(minecraft.player.getScoreboardName());
        DisplaySlot slot = team == null ? null : DisplaySlot.teamColorToSlot(team.getColor());
        Objective shown = slot == null ? null : scoreboard.getDisplayObjective(slot);
        if (shown == null) shown = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (shown == null) return 0;
        int lines = (int) Math.min(15, scoreboard.listPlayerScores(shown).stream().filter(score -> !score.isHidden()).count());
        return height / 2 + lines * 9 / 3 + 2;
    }

    private record Screen(GuiGraphics graphics, Font font) implements LegionPanel.Canvas {
        @Override
        public void sprite(int u, int v, int width, int height, int x, int y, int color) {
            graphics.setColor((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, (color >>> 24) / 255F);
            RenderSystem.enableBlend();
            graphics.blit(TEXTURE, x, y, u, v, width, height, TEXTURE_WIDTH, TEXTURE_HEIGHT);
            graphics.setColor(1, 1, 1, 1);
        }

        @Override
        public void fill(int x0, int y0, int x1, int y1, int color) {
            graphics.fill(x0, y0, x1, y1, color);
        }

        @Override
        public void portrait(int slot, int x0, int y0, int x1, int y1, int cutAt, int color) {
            Creature creature = ClientLegion.in(slot);
            if (creature != null) ShadowPortraits.drawBust(graphics, creature, x0, y0, x1, y1, cutAt, color);
        }

        @Override
        public void name(int slot, int x, int y, float strength) {
            Creature creature = ClientLegion.in(slot);
            // Text with next to no strength is drawn as if it had all of it.
            int alpha = Mth.clamp(Math.round(strength * 255), 0, 255);
            if (creature == null || alpha < 8) return;
            String name = ClientLegion.nameOf(creature).getString();
            int left = x - font.width(name) - 7, free = y > graphics.guiHeight() - BARS ? graphics.guiWidth() / 2 + HALF_HOTBAR : graphics.guiWidth() / 2;
            if (left < free) return;
            graphics.fill(left, y - 6, x, y + 6, alpha * 0xE0 / 255 << 24 | 0x100D17);
            graphics.fill(left, y - 6, left + 1, y + 6, alpha << 24 | 0xFFC84A);
            graphics.drawString(font, name, left + 4, y - 4, alpha << 24 | 0xF1EBFF, false);
        }
    }
}
