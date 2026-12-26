package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.nations.WorldView;
import io.github.felipebfranco.soberania.bridge.npc.ItemNames;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/** The kingdoms on the left, the chosen one on the right, and the chronicle below. Same parchment as the dialogues. */
public final class WorldScreen extends Screen {
    private static final int PADDING = 10;
    private static final int LIST_WIDTH = 104;
    private static final int ROW = 13;
    private static final int PARCHMENT = 0xF2EAD9B0;
    private static final int SELECTED = 0x405A3E1B;
    private static final int BORDER = 0xFF5A3E1B;
    private static final int INK = 0xFF2E2010;
    private static final int TITLE = 0xFF7A1F12;

    private final WorldView view;
    private List<FormattedCharSequence> chronicle = List.of();
    private List<FormattedCharSequence> page = List.of();
    private int selected;
    private int scroll;
    /** First nation in sight: with many kingdoms the list does not fit. */
    private int firstRow;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int chronicleTop;

    private WorldScreen(WorldView view) {
        super(Component.literal("O mundo, dia " + view.day()));
        this.view = view;
    }

    public static void show(WorldView view) {
        Minecraft.getInstance().setScreen(new WorldScreen(view));
    }

    @Override
    protected void init() {
        panelWidth = Math.min(420, width - 16);
        panelHeight = Math.min(260, height - 16);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        chronicleTop = top + Math.max(panelHeight * 60 / 100, PADDING + 18 + Math.min(8, view.nations().size()) * ROW);
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (String news : view.chronicle()) lines.addAll(font.split(Component.literal(news), panelWidth - 2 * PADDING));
        chronicle = lines;
        select(selected);
    }

    private void select(int index) {
        selected = Mth.clamp(index, 0, Math.max(0, view.nations().size() - 1));
        firstRow = Mth.clamp(firstRow, Math.max(0, selected - listRows() + 1), selected);
        List<FormattedCharSequence> lines = new ArrayList<>();
        if (!view.nations().isEmpty()) {
            for (String line : view.nations().get(selected).lines()) {
                if (line.isEmpty()) lines.add(FormattedCharSequence.EMPTY);
                else lines.addAll(font.split(Component.literal(ItemNames.read(line)), panelWidth - LIST_WIDTH - 3 * PADDING));
            }
        }
        page = lines;
    }

    private int rowAt(double x, double y) {
        int row = Mth.floor((y - listTop()) / ROW);
        boolean inside = overList(x, y) && row >= 0 && row < listRows() && firstRow + row < view.nations().size();
        return inside ? firstRow + row : -1;
    }

    private boolean overList(double x, double y) {
        return x >= left + PADDING && x < left + PADDING + LIST_WIDTH && y >= listTop() && y < chronicleTop;
    }

    private int listRows() {
        return Math.max(1, (chronicleTop - 3 - listTop()) / ROW);
    }

    private int listTop() {
        return top + PADDING + font.lineHeight + 7;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int row = rowAt(x, y);
        if (row < 0) return super.mouseClicked(x, y, button);
        select(row);
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (overList(x, y)) {
            firstRow = Mth.clamp(firstRow - (int) Math.signum(vertical), 0, Math.max(0, view.nations().size() - listRows()));
            return true;
        }
        scroll = Mth.clamp(scroll - (int) Math.signum(vertical) * 2, 0, Math.max(0, chronicle.size() - chronicleRows()));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN || key == org.lwjgl.glfw.GLFW.GLFW_KEY_UP) {
            select(selected + (key == org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN ? 1 : -1));
            return true;
        }
        if (minecraft != null && minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    private int chronicleRows() {
        return Math.max(1, (top + panelHeight - PADDING - chronicleTop - font.lineHeight - 7) / (font.lineHeight + 1));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(left - 1, top - 1, left + panelWidth + 1, top + panelHeight + 1, BORDER);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PARCHMENT);
        heading(graphics, title, top + PADDING);
        int y = listTop();
        for (int i = firstRow; i < Math.min(view.nations().size(), firstRow + listRows()); i++, y += ROW) {
            WorldView.Entry nation = view.nations().get(i);
            if (i == selected || rowAt(mouseX, mouseY) == i) graphics.fill(left + PADDING, y, left + PADDING + LIST_WIDTH, y + ROW - 1, SELECTED);
            graphics.fill(left + PADDING + 2, y + 2, left + PADDING + 9, y + 9, BORDER);
            graphics.fill(left + PADDING + 3, y + 3, left + PADDING + 8, y + 8, 0xFF000000 | nation.color());
            graphics.drawString(font, font.plainSubstrByWidth(nation.name(), LIST_WIDTH - 14), left + PADDING + 13, y + 2, INK, false);
        }
        if (firstRow + listRows() < view.nations().size()) graphics.drawString(font, "▼", left + PADDING + LIST_WIDTH - 7, y - ROW + 2, TITLE, false);
        if (firstRow > 0) graphics.drawString(font, "▲", left + PADDING + LIST_WIDTH - 7, listTop() + 2, TITLE, false);
        draw(graphics, page, 0, left + 2 * PADDING + LIST_WIDTH, listTop() + 1, chronicleTop - 4);
        heading(graphics, Component.literal("Crônica"), chronicleTop);
        draw(graphics, chronicle, scroll, left + PADDING, chronicleTop + font.lineHeight + 6, top + panelHeight - PADDING + 2);
    }

    private void heading(GuiGraphics graphics, Component text, int y) {
        graphics.drawString(font, text, left + PADDING, y, TITLE, false);
        graphics.fill(left + PADDING, y + font.lineHeight + 2, left + panelWidth - PADDING, y + font.lineHeight + 3, BORDER);
    }

    private void draw(GuiGraphics graphics, List<FormattedCharSequence> lines, int from, int x, int y, int bottom) {
        for (int i = from; i < lines.size() && y + font.lineHeight <= bottom; i++, y += font.lineHeight + 1) {
            graphics.drawString(font, lines.get(i), x, y, INK, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
