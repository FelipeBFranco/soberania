package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.client.ClientMissions.Shown;
import io.github.felipebfranco.soberania.bridge.client.ClientMissions.Task;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.tensura.client.TensuraKeybinds;
import io.github.manasmods.tensura.client.screen.widgets.OverlayElement;
import io.github.manasmods.tensura.config.client.HudConfig;
import io.github.manasmods.tensura.handler.client.OverlayHandler;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** The missions the player carries, at the side of the screen, dressed like the team of shadows on the other side. */
final class MissionHud {
    private static final int WIDEST = 132, NARROWEST = 84, INSET = 5, LINE = 9;
    /** Where the game writes the chat: how high its closed box goes. And the bars over the hotbar. */
    private static final int CHAT = 130, BARS = 52;
    private static final int ARRIVING = 260, FLASH = 700;
    private static final int GOLD = 0xFFC84A, PALE = 0xD8CFEA, GREY = 0x8F84A8, GREEN = 0x6BD86B, PURPLE = 0x8A4FD8;

    private MissionHud() {}

    /** One mission, cut in the lines that fit. */
    private record Card(Shown mission, int tall, List<List<FormattedCharSequence>> texts) {}

    static void draw(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        List<Shown> missions = ClientMissions.shown();
        // The open chat takes this whole side.
        if (missions.isEmpty() || !BridgeConfig.MISSION_HUD.get() || minecraft.player == null || minecraft.player.isSpectator()
            || minecraft.screen instanceof ChatScreen || minecraft.getDebugOverlay().showDebugScreen()) return;

        boolean right = BridgeConfig.MISSION_SIDE.get() == BridgeConfig.Side.DIREITA;
        int screenWidth = graphics.guiWidth(), height = graphics.guiHeight(), width = Math.clamp(screenWidth * 2 / 7, NARROWEST, WIDEST);
        Font font = minecraft.font;
        List<Card> cards = new ArrayList<>();
        for (Shown mission : missions) cards.add(cut(font, mission, width));
        int[] tall = cards.stream().mapToInt(Card::tall).toArray();
        int[] first = IntStream.range(0, cards.size()).boxed().sorted(Comparator.comparingLong(i -> -missions.get(i).changedAt())).mapToInt(i -> i).toArray();

        HudConfig tensura = ConfigRegistry.getConfig(HudConfig.class);
        OverlayElement abilities = OverlayHandler.ABILITIES_LAYER;
        int from, side, to, edge;
        if (right) {
            from = Math.max(MinimapArea.bottom(screenWidth, height), LegionHud.effects(minecraft.player));
            side = to = height - BARS;
            edge = screenWidth - (ClientLegion.size() > 0 && BridgeConfig.SHADOW_HUD.get() ? LegionPanel.WIDTH + 2 : 0);
        } else {
            from = tensura.tensuraHud ? Math.max(under(OverlayHandler.STATUS_LAYER, tensura.status.render, width, height), statusBars(tensura, height)) : 0;
            boolean stand = tensura.tensuraHud && tensura.abilities.render && abilities.getPosX() < width;
            side = stand ? (int) abilities.getPosY() : height;
            to = Math.max(height - CHAT, from + 40);
            edge = 0;
        }
        from += 3 + BridgeConfig.MISSION_DOWN.get();
        to = Math.max(to, from + 40);
        MissionLayout layout = MissionLayout.fit(from, side, to, tall, first);
        if (layout.aside() && !right) {
            // While the player looks through the abilities, their names open over this very place.
            if (TensuraKeybinds.NEXT_ABILITY_MODE.isDown() || TensuraKeybinds.PREVIOUS_ABILITY_MODE.isDown()) return;
            edge = (int) (abilities.getPosX() + 41 * abilities.getScale()) + 2;
        }
        long now = Util.getMillis();
        for (int i = 0; i < layout.shown(); i++) {
            Shown mission = missions.get(i);
            float away = 1 - Math.clamp((now - mission.cameAt()) / (float) ARRIVING, 0, 1);
            int slide = Math.round(away * away * width);
            int x = right ? edge - width + slide : edge - slide;
            graphics.enableScissor(right ? edge - width : edge, layout.y()[i], right ? edge : edge + width, layout.y()[i] + (layout.open()[i] ? tall[i] : MissionLayout.SHORT));
            if (layout.open()[i]) open(graphics, font, cards.get(i), x, layout.y()[i], width, right, now);
            else closed(graphics, font, mission, x, layout.y()[i], width, right, now);
            graphics.disableScissor();
        }
        if (layout.shown() < missions.size()) {
            int x = right ? edge - width : edge, y = layout.y()[layout.shown()];
            box(graphics, x, y, width, MissionLayout.SHORT, right, GREY);
            graphics.drawString(font, Component.translatable("soberania_bridge.missao.mais", missions.size() - layout.shown()), x + INSET, y + 3, 0xFF000000 | GREY, false);
        }
    }

    /** The first line under a piece of Tensura's own display, if it stands in the way. */
    private static int under(OverlayElement piece, boolean drawn, int width, int height) {
        return drawn && piece.getPosX() < width && piece.getPosY() < height / 3F ? (int) Math.ceil(piece.getPosY() + piece.getHeight()) : 0;
    }

    /** Where they stand by themselves is counted in their own scale. */
    private static int statusBars(HudConfig tensura, int height) {
        OverlayElement bars = OverlayHandler.STATUS_BARS_LAYER;
        if (!tensura.statusBars.render) return 0;
        if (tensura.statusBars.defaultRendering) return tensura.status.side == 0 ? (int) Math.ceil(bars.getPosY() * bars.getScale() + bars.getHeight()) : 0;
        return under(bars, true, WIDEST, height);
    }

    private static Card cut(Font font, Shown mission, int width) {
        List<List<FormattedCharSequence>> texts = new ArrayList<>();
        int room = width - 2 * INSET, tall = 3 + LINE + 1;
        if (mission.complete()) {
            texts.add(lines(font, mission.where(), room));
            tall += texts.getFirst().size() * LINE;
        } else {
            for (Task task : mission.tasks()) {
                List<FormattedCharSequence> text = lines(font, task.text(), room - font.width(count(task)) - 4);
                texts.add(text);
                tall += text.size() * LINE + (task.amount() > 1 ? 4 : 0);
            }
        }
        return new Card(mission, tall + 2, texts);
    }

    /** At most two. What is left over ends in dots. */
    private static List<FormattedCharSequence> lines(Font font, String text, int room) {
        List<FormattedText> parts = font.getSplitter().splitLines(text, room, net.minecraft.network.chat.Style.EMPTY);
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (int i = 0; i < Math.min(2, parts.size()); i++) {
            String part = parts.get(i).getString();
            lines.add(Language.getInstance().getVisualOrder(FormattedText.of(i == 1 && parts.size() > 2 ? shorten(font, part + "...", room) : part)));
        }
        return lines;
    }

    private static String shorten(Font font, String text, int room) {
        if (font.width(text) <= room) return text;
        String bare = text.endsWith("...") ? text.substring(0, text.length() - 3) : text;
        return font.plainSubstrByWidth(bare, room - font.width("...")).stripTrailing() + "...";
    }

    private static String count(Task task) {
        return task.amount() > 1 ? task.done() + "/" + task.amount() : task.isDone() ? "1/1" : "0/1";
    }

    private static void open(GuiGraphics graphics, Font font, Card card, int x, int y, int width, boolean right, long now) {
        Shown mission = card.mission();
        int color = mission.complete() ? GREEN : GOLD, inner = x + INSET, end = x + width - INSET;
        box(graphics, x, y, width, card.tall(), right, mission.complete() ? GREEN : PURPLE);
        graphics.drawString(font, shorten(font, mission.title(), width - 2 * INSET), inner, y + 3, 0xFF000000 | color, false);
        int at = y + 3 + LINE + 1;
        if (mission.complete()) {
            for (FormattedCharSequence line : card.texts().getFirst()) {
                graphics.drawString(font, line, inner, at, 0xFF000000 | PALE, false);
                at += LINE;
            }
        } else {
            for (int i = 0; i < mission.tasks().size(); i++) {
                Task task = mission.tasks().get(i);
                String count = count(task);
                int shade = 0xFF000000 | (task.isDone() ? GREEN : PALE);
                graphics.drawString(font, count, end - font.width(count), at, 0xFF000000 | (task.isDone() ? GREEN : GOLD), false);
                for (FormattedCharSequence line : card.texts().get(i)) {
                    graphics.drawString(font, line, inner, at, shade, false);
                    at += LINE;
                }
                if (task.amount() <= 1) continue;
                int full = task.done() <= 0 ? 0 : Math.max(1, Math.round((end - inner) * Math.min(1F, task.done() / (float) task.amount())));
                graphics.fill(inner, at, end, at + 2, 0xFF221A33);
                graphics.fill(inner, at, inner + full, at + 1, 0xFF000000 | (task.isDone() ? GREEN : 0xB07BFF));
                graphics.fill(inner, at + 1, inner + full, at + 2, 0xFF000000 | (task.isDone() ? 0x4B974B : PURPLE));
                at += 4;
            }
        }
        flash(graphics, mission, x, y, width, card.tall(), now);
    }

    private static void closed(GuiGraphics graphics, Font font, Shown mission, int x, int y, int width, boolean right, long now) {
        String count = mission.done() + "/" + mission.amount();
        int end = x + width - INSET, color = mission.complete() ? GREEN : GOLD;
        box(graphics, x, y, width, MissionLayout.SHORT, right, mission.complete() ? GREEN : PURPLE);
        graphics.drawString(font, shorten(font, mission.title(), width - 2 * INSET - font.width(count) - 4), x + INSET, y + 3, 0xFF000000 | color, false);
        graphics.drawString(font, count, end - font.width(count), y + 3, 0xFF000000 | color, false);
        flash(graphics, mission, x, y, width, MissionLayout.SHORT, now);
    }

    private static void box(GuiGraphics graphics, int x, int y, int width, int tall, boolean right, int edge) {
        graphics.fill(x, y, x + width, y + tall, 0xE0100D17);
        graphics.fill(x, y, x + width, y + 1, 0xFF221A33);
        graphics.fill(x, y + tall - 1, x + width, y + tall, 0xFF06040B);
        int bar = right ? x + width - 2 : x;
        graphics.fill(bar, y, bar + 2, y + tall, 0xFF000000 | edge);
        graphics.fill(right ? bar - 1 : bar + 2, y, right ? bar : bar + 3, y + tall, 0xFF06040B);
    }

    private static void flash(GuiGraphics graphics, Shown mission, int x, int y, int width, int tall, long now) {
        float fresh = 1 - Math.clamp((now - mission.changedAt()) / (float) FLASH, 0, 1);
        if (fresh > 0) graphics.fill(x, y, x + width, y + tall, Math.round(fresh * fresh * 120) << 24 | (mission.complete() ? GREEN : 0xD9B8FF));
    }
}
