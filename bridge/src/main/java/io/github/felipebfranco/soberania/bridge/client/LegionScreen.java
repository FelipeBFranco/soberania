package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.network.LegionPayload.Creature;
import io.github.felipebfranco.soberania.bridge.network.LegionRequestPayload;
import io.github.felipebfranco.soberania.bridge.network.LegionStatePayload;
import io.github.felipebfranco.soberania.bridge.shadow.LegionRequests;
import io.github.felipebfranco.soberania.bridge.shadow.ShadowRules;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The shadow legion: the slots on top, each with its creature alive, the whole collection below, and what is known of the creature at the
 * side. Dark as the inside of a shadow, and the chosen slot rises out of it in gold.
 */
final class LegionScreen extends Screen {
    static final int GOLD = 0xFFFFC84A, VIOLET = 0xFFB06BFF, PALE = 0xFFD8CFEA, RED = 0xFFFF6B6B;
    private static final int FAINT = 0xFF8E82A6;
    private static final int BACK = 0xF2100D17, EDGE = 0xFF3A2A5E, WELL = 0xFF0A0810, WELL_CHOSEN = 0xFF24163D;

    private static final int PAD = 8, GAP = 3, RISE = 5;
    private static final int CELL = 26, SCROLL_BAR = 3;
    private static final int BUTTON = 15;
    private static final int SHAKE_MS = 350, MESSAGE_MS = 4000;

    private record Button(int x, int y, int width, Component text, boolean main, Runnable action) {
        boolean holds(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + BUTTON;
        }
    }

    private int left, top, panelWidth, panelHeight;
    private int slotWidth, slotHeight, slotsLeft, slotsTop;
    private int gridTop, gridBottom, gridWidth, columns;
    private int sheetLeft;
    private int scroll;
    private boolean scrolling;
    private EditBox search;
    private String wanted = "";
    private List<Creature> shown = List.of();
    private List<Button> buttons = List.of();
    /** The creature of the collection the sheet talks about; null for the one in the chosen slot. */
    @Nullable private Creature looked;
    @Nullable private Component message;
    private boolean refusal;
    private long messageAt;

    LegionScreen() {
        super(Component.translatable("soberania_bridge.sombras.titulo"));
    }

    @Override
    protected void init() {
        panelWidth = Math.min(width - 8, 440);
        panelHeight = Math.min(height - 8, 270);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;

        int count = Math.max(1, ClientLegion.size());
        slotWidth = Math.min(54, (panelWidth - 2 * PAD - (count - 1) * GAP) / count);
        slotHeight = Mth.clamp(panelHeight / 4, 40, Math.max(40, Math.min(62, slotWidth * 3 / 2)));
        slotsLeft = left + (panelWidth - count * slotWidth - (count - 1) * GAP) / 2;
        slotsTop = top + 20 + RISE;

        int sheetWidth = Mth.clamp(panelWidth * 34 / 100, 100, 150);
        sheetLeft = left + panelWidth - PAD - sheetWidth;
        gridWidth = sheetLeft - GAP * 2 - (left + PAD);
        columns = Math.max(1, (gridWidth - SCROLL_BAR - 1) / CELL);
        int belowButtons = slotsTop + slotHeight + 4 + BUTTON + 4;
        gridTop = belowButtons + 15;
        gridBottom = top + panelHeight - 13;

        search = new EditBox(font, left + PAD + 4, belowButtons + 3, gridWidth - 8, 10, Component.translatable("soberania_bridge.sombras.procurar"));
        search.setBordered(false);
        search.setMaxLength(40);
        search.setTextColor(PALE);
        search.setHint(Component.translatable("soberania_bridge.sombras.procurar").withColor(FAINT));
        search.setValue(wanted);
        search.setResponder(text -> {
            wanted = text;
            scroll = 0;
            filter();
        });
        addRenderableWidget(search);
        filter();
        placeButtons();
    }

    /** The server changed who is where. */
    void refresh() {
        rebuildWidgets();
    }

    void refuse(Component why) {
        say(why, true);
        click(0.6F);
    }

    private void say(Component text, boolean isRefusal) {
        message = text;
        refusal = isRefusal;
        messageAt = Util.getMillis();
    }

    private void filter() {
        String part = plain(wanted);
        List<Creature> found = new ArrayList<>();
        for (Creature creature : ClientLegion.book()) {
            if (part.isEmpty() || plain(ClientLegion.nameOf(creature).getString()).contains(part) || creature.id().toString().contains(part)) found.add(creature);
        }
        found.sort(Comparator.comparing(creature -> plain(ClientLegion.nameOf(creature).getString())));
        shown = found;
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    /** Accents and case do not matter when searching. */
    private static String plain(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }

    private void placeButtons() {
        int slot = ClientLegion.chosen();
        boolean out = ClientLegion.place(slot).state() == LegionStatePayload.OUT;
        int y = slotsTop + slotHeight + 4;
        int each = (panelWidth - 2 * PAD - 3 * GAP) / 4;
        List<Button> made = new ArrayList<>();
        int x = left + PAD;
        made.add(new Button(x, y, each, label("invocar_todas"), true, () -> ask(LegionRequests.SUMMON_ALL)));
        made.add(new Button(x + (each + GAP), y, each, label(out ? "recolher_esta" : "invocar_esta"), true, () -> ask(out ? LegionRequests.RECALL : LegionRequests.SUMMON)));
        made.add(new Button(x + 2 * (each + GAP), y, each, label("recolher_todas"), false, () -> ask(LegionRequests.RECALL_ALL)));
        made.add(new Button(x + 3 * (each + GAP), y, each, label("esvaziar"), false, () -> ask(LegionRequests.ASSIGN)));
        buttons = made;
    }

    private static MutableComponent label(String key, Object... args) {
        return Component.translatable("soberania_bridge.sombras." + key, args);
    }

    private void ask(int action) {
        LegionRequestPayload.send(action, ClientLegion.chosen(), Optional.empty());
    }

    // Drawing.

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        ShadowPortraits.newFrame();
        placeButtons();
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(font, title, left + PAD, top + 7, VIOLET, true);
        Component count = label("contagem", ClientLegion.book().size());
        graphics.drawString(font, count, left + panelWidth - PAD - font.width(count), top + 7, FAINT, false);

        for (int i = 0; i < ClientLegion.size(); i++) if (i != ClientLegion.chosen()) drawSlot(graphics, i, mouseX, mouseY);
        drawSlot(graphics, ClientLegion.chosen(), mouseX, mouseY);
        for (Button button : buttons) drawButton(graphics, button, mouseX, mouseY);
        Creature hovered = drawCollection(graphics, mouseX, mouseY);
        drawSheet(graphics, hovered != null ? hovered : looked != null ? looked : ClientLegion.in(ClientLegion.chosen()));
        drawMessage(graphics);
        if (hovered != null) graphics.renderTooltip(font, ClientLegion.nameOf(hovered), mouseX, mouseY);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xA0000000);
        frame(graphics, left, top, panelWidth, panelHeight, BACK, EDGE);
        graphics.fill(left + PAD, gridTop - 15, left + PAD + gridWidth, gridTop - 2, WELL);
    }

    private static void frame(GuiGraphics graphics, int x, int y, int width, int height, int fill, int edge) {
        graphics.fill(x, y, x + width, y + height, edge);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, fill);
    }

    private int slotLeft(int slot) {
        return slotsLeft + slot * (slotWidth + GAP) + shake();
    }

    /** The whole row trembles when the legion refuses. */
    private int shake() {
        long since = Util.getMillis() - messageAt;
        return !refusal || message == null || since > SHAKE_MS ? 0 : Math.round(Mth.sin(since / 18F) * 4 * (1 - since / (float) SHAKE_MS));
    }

    private void drawSlot(GuiGraphics graphics, int slot, int mouseX, int mouseY) {
        if (slot >= ClientLegion.size()) return;
        boolean chosen = slot == ClientLegion.chosen();
        LegionStatePayload.Place place = ClientLegion.place(slot);
        int wait = ClientLegion.waitOf(slot);
        int x = slotLeft(slot), y = slotsTop - (chosen ? RISE : 0);
        Creature creature = ClientLegion.in(slot);

        if (chosen) {
            float pulse = 0.5F + 0.5F * Mth.sin(Util.getMillis() / 220F);
            int glow = (int) (60 + 80 * pulse) << 24 | GOLD & 0xFFFFFF;
            graphics.fill(x - 3, y - 3, x + slotWidth + 3, y + slotHeight + 3, glow);
            graphics.fill(x - 2, y - 2, x + slotWidth + 2, y + slotHeight + 2, GOLD);
        }
        frame(graphics, x, y, slotWidth, slotHeight, chosen ? WELL_CHOSEN : WELL, chosen ? 0xFF000000 : place.state() == LegionStatePayload.OUT ? VIOLET : EDGE);
        if (creature != null) {
            float light = wait > 0 ? 0.12F : 1;
            ShadowPortraits.draw(graphics, creature, x + 1, y + 9, x + slotWidth - 1, y + slotHeight - 12, 25, light);
        }

        graphics.pose().pushPose();
        // Over the creature, however big it is.
        graphics.pose().translate(0, 0, 250);
        graphics.drawString(font, String.valueOf((slot + 1) % 10), x + 3, y + 2, chosen ? GOLD : FAINT, true);
        if (creature != null && creature.boss()) graphics.drawString(font, "★", x + slotWidth - 9, y + 2, GOLD, true);
        int textTop = y + slotHeight - 11;
        if (creature == null) {
            drawFitted(graphics, label("vazio").getString(), x + 2, y + slotHeight / 2 - 4, slotWidth - 4, FAINT);
        } else if (wait > 0) {
            boolean locked = place.state() == LegionStatePayload.LOCKED;
            drawFitted(graphics, label("volta_em", ShadowRules.clock(wait)).getString(), x + 2, textTop, slotWidth - 4, locked ? RED : PALE);
        } else {
            boolean out = place.state() == LegionStatePayload.OUT;
            drawFitted(graphics, label(out ? "em_campo" : "na_sombra").getString(), x + 2, textTop, slotWidth - 4, out ? VIOLET : FAINT);
            graphics.fill(x + 2, y + slotHeight - 3, x + slotWidth - 2, y + slotHeight - 1, 0xFF000000);
            graphics.fill(x + 2, y + slotHeight - 3, x + 2 + Math.round((slotWidth - 4) * place.life()), y + slotHeight - 1, lifeColor(place.life()));
        }
        boolean hovered = slotAt(mouseX, mouseY) == slot;
        if (!chosen) graphics.fill(x, y, x + slotWidth, y + slotHeight, hovered ? 0x22FFFFFF : 0x60000000);
        graphics.pose().popPose();
    }

    static int lifeColor(float life) {
        return life > 0.5F ? 0xFF6BD86B : life > 0.25F ? 0xFFE8B23A : 0xFFE04B4B;
    }

    /** Shrinks the text down to half when it does not fit, and cuts it only after that. */
    static void drawFitted(GuiGraphics graphics, String text, int x, int y, int room, int color) {
        Font font = Minecraft.getInstance().font;
        float scale = Mth.clamp(room / (float) Math.max(1, font.width(text)), 0.5F, 1);
        String cut = font.plainSubstrByWidth(text, (int) (room / scale) + 1);
        graphics.pose().pushPose();
        graphics.pose().translate(x + (room - font.width(cut) * scale) / 2, y + 4 * (1 - scale), 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, cut, 0, 0, color, true);
        graphics.pose().popPose();
    }

    private void drawButton(GuiGraphics graphics, Button button, int mouseX, int mouseY) {
        boolean hovered = button.holds(mouseX, mouseY);
        frame(graphics, button.x, button.y, button.width, BUTTON, hovered ? 0xFF4A2E80 : button.main ? 0xFF2E1D52 : 0xFF1A1426, hovered ? GOLD : button.main ? VIOLET : EDGE);
        drawFitted(graphics, button.text.getString(), button.x + 3, button.y + 4, button.width - 6, hovered ? GOLD : PALE);
    }

    /** Returns the creature under the mouse. */
    @Nullable
    private Creature drawCollection(GuiGraphics graphics, int mouseX, int mouseY) {
        int x0 = left + PAD;
        graphics.fill(x0, gridTop, x0 + gridWidth, gridBottom, WELL);
        if (shown.isEmpty()) {
            List<FormattedCharSequence> lines = font.split(label(ClientLegion.book().isEmpty() ? "colecao_vazia" : "nada_encontrado"), gridWidth - 12);
            for (int i = 0; i < lines.size(); i++) graphics.drawString(font, lines.get(i), x0 + 6, gridTop + 6 + i * 10, FAINT, false);
            return null;
        }
        Creature hovered = creatureAt(mouseX, mouseY);
        Creature chosen = ClientLegion.in(ClientLegion.chosen());
        int first = scroll / CELL;
        for (int row = first; row * CELL - scroll < gridBottom - gridTop; row++) {
            for (int column = 0; column < columns; column++) {
                int index = row * columns + column;
                if (index >= shown.size()) break;
                drawCell(graphics, shown.get(index), x0 + column * CELL, gridTop + row * CELL - scroll, hovered, chosen);
            }
        }
        int max = maxScroll();
        if (max > 0) {
            int tall = gridBottom - gridTop, thumb = Math.max(12, tall * tall / (tall + max));
            int y = gridTop + (tall - thumb) * scroll / max;
            graphics.fill(x0 + gridWidth - SCROLL_BAR, gridTop, x0 + gridWidth, gridBottom, 0xFF1A1426);
            graphics.fill(x0 + gridWidth - SCROLL_BAR, y, x0 + gridWidth, y + thumb, VIOLET);
        }
        return hovered;
    }

    private void drawCell(GuiGraphics graphics, Creature creature, int x, int y, @Nullable Creature hovered, @Nullable Creature chosen) {
        int uses = 0;
        for (int i = 0; i < ClientLegion.size(); i++) {
            Creature used = ClientLegion.in(i);
            if (used != null && used.id().equals(creature.id())) uses++;
        }
        boolean isChosen = chosen != null && chosen.id().equals(creature.id());
        int y0 = Math.max(gridTop, y + 1), y1 = Math.min(gridBottom, y + CELL - 1);
        if (y1 <= y0) return;
        graphics.enableScissor(x, gridTop, x + CELL, gridBottom);
        frame(graphics, x + 1, y + 1, CELL - 2, CELL - 2, creature == hovered ? 0xFF2E1D52 : 0xFF14101F, isChosen ? GOLD : creature.boss() ? 0xFFB08A2E : uses > 0 ? VIOLET : 0xFF241B38);
        graphics.disableScissor();
        // The portrait clips itself: one cut by the edge of the list only shows when at least half of it fits.
        if (y1 - y0 > CELL / 2) ShadowPortraits.draw(graphics, creature, x + 2, y0 + 1, x + CELL - 2, y1 - 1, 25, ClientLegion.lockOf(creature) > 0 ? 0.12F : 1);
        graphics.enableScissor(x, gridTop, x + CELL, gridBottom);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 250);
        if (uses > 1) graphics.drawString(font, String.valueOf(uses), x + CELL - 9, y + CELL - 10, GOLD, true);
        if (ClientLegion.lockOf(creature) > 0) drawFitted(graphics, ShadowRules.clock(ClientLegion.lockOf(creature)), x + 2, y + CELL - 11, CELL - 4, RED);
        graphics.pose().popPose();
        graphics.disableScissor();
    }

    private void drawSheet(GuiGraphics graphics, @Nullable Creature creature) {
        int x = sheetLeft, y = gridTop - 15, wide = left + panelWidth - PAD - x;
        frame(graphics, x, y, wide, gridBottom - y, WELL, EDGE);
        if (creature == null) {
            List<FormattedCharSequence> lines = font.split(label("como_usar"), wide - 10);
            for (int i = 0; i < lines.size() && y + 6 + i * 10 < gridBottom - 8; i++) graphics.drawString(font, lines.get(i), x + 5, y + 6 + i * 10, FAINT, false);
            return;
        }
        float strength = ClientLegion.strength();
        List<Component[]> lines = List.of(
            line("ficha.vida", number(creature.life() * strength)),
            line("ficha.dano", number(creature.blow() * strength)),
            line("ficha.ep", number(creature.ep())),
            line("ficha.custo", number(creature.cost())),
            line("ficha.recarga", ShadowRules.clock(creature.restTicks())),
            line("ficha.tipo", label(creature.boss() ? "ficha.chefe" : "ficha.comum").getString()),
            line("ficha.mortes", number(creature.kills())));
        int portrait = Math.min(70, gridBottom - y - 14 - lines.size() * 10 - 4);
        drawFitted(graphics, ClientLegion.nameOf(creature).getString(), x + 4, y + 4, wide - 8, creature.boss() ? GOLD : PALE);
        int textTop = y + 15;
        if (portrait >= 24) {
            ShadowPortraits.draw(graphics, creature, x + 4, textTop, x + wide - 4, textTop + portrait, (Util.getMillis() / 25) % 360, 1);
            textTop += portrait + 2;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 250);
        for (Component[] line : lines) {
            if (textTop + 8 > gridBottom) break;
            graphics.drawString(font, line[0], x + 5, textTop, FAINT, false);
            graphics.drawString(font, line[1], x + wide - 5 - font.width(line[1]), textTop, PALE, false);
            textTop += 10;
        }
        graphics.pose().popPose();
    }

    private static Component[] line(String key, String value) {
        return new Component[] {label(key), Component.literal(value)};
    }

    private static String number(double value) {
        return value < 100 && value != Math.rint(value) ? String.format("%.1f", value) : String.format("%,.0f", value);
    }

    private void drawMessage(GuiGraphics graphics) {
        Component text = message != null && Util.getMillis() - messageAt < MESSAGE_MS ? message : label("ajuda");
        boolean alert = text == message && refusal;
        drawFitted(graphics, text.getString(), left + PAD, top + panelHeight - 11, panelWidth - 2 * PAD, alert ? RED : text == message ? GOLD : FAINT);
    }

    // Input.

    private int slotAt(double x, double y) {
        for (int i = 0; i < ClientLegion.size(); i++) {
            int x0 = slotsLeft + i * (slotWidth + GAP);
            if (x >= x0 && x < x0 + slotWidth && y >= slotsTop - RISE && y < slotsTop + slotHeight) return i;
        }
        return -1;
    }

    private boolean overGrid(double x, double y) {
        return x >= left + PAD && x < left + PAD + gridWidth && y >= gridTop && y < gridBottom;
    }

    @Nullable
    private Creature creatureAt(double x, double y) {
        if (!overGrid(x, y)) return null;
        int column = Mth.floor((x - left - PAD) / CELL), row = Mth.floor((y - gridTop + scroll) / CELL);
        int index = row * columns + column;
        return column < columns && index >= 0 && index < shown.size() ? shown.get(index) : null;
    }

    private int maxScroll() {
        int rows = (shown.size() + columns - 1) / Math.max(1, columns);
        return Math.max(0, rows * CELL - (gridBottom - gridTop));
    }

    private void choose(int slot) {
        if (slot < 0 || slot >= ClientLegion.size()) return;
        ClientLegion.choose(slot);
        looked = null;
        click(1);
        LegionRequestPayload.send(LegionRequests.CHOOSE, slot, Optional.empty());
        say(label("espaco_escolhido", slot + 1), false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int key) {
        if (super.mouseClicked(mouseX, mouseY, key)) return true;
        setFocused(null);
        int slot = slotAt(mouseX, mouseY);
        if (slot >= 0) {
            choose(slot);
            if (key == GLFW.GLFW_MOUSE_BUTTON_RIGHT && ClientLegion.in(slot) != null) ask(LegionRequests.ASSIGN);
            return true;
        }
        for (Button button : buttons) {
            if (!button.holds(mouseX, mouseY)) continue;
            click(1);
            button.action.run();
            return true;
        }
        if (overGrid(mouseX, mouseY) && mouseX >= left + PAD + gridWidth - SCROLL_BAR - 1 && maxScroll() > 0) {
            scrolling = true;
            return mouseDragged(mouseX, mouseY, key, 0, 0);
        }
        Creature creature = creatureAt(mouseX, mouseY);
        if (creature == null) return false;
        looked = creature;
        click(1);
        // The right button only looks.
        if (key == GLFW.GLFW_MOUSE_BUTTON_LEFT) LegionRequestPayload.send(LegionRequests.ASSIGN, ClientLegion.chosen(), Optional.of(creature.id()));
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int key, double moveX, double moveY) {
        if (!scrolling) return super.mouseDragged(mouseX, mouseY, key, moveX, moveY);
        scroll = Mth.clamp((int) ((mouseY - gridTop) / (gridBottom - gridTop) * maxScroll()), 0, maxScroll());
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int key) {
        scrolling = false;
        return super.mouseReleased(mouseX, mouseY, key);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double sideways, double lines) {
        if (!overGrid(mouseX, mouseY)) return super.mouseScrolled(mouseX, mouseY, sideways, lines);
        scroll = Mth.clamp(scroll - (int) Math.round(lines * CELL), 0, maxScroll());
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (search.isFocused()) {
            if (key == GLFW.GLFW_KEY_ENTER) setFocused(null);
            // The key of the inventory is a letter like any other here.
            else if (key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_TAB) search.keyPressed(key, scanCode, modifiers);
            else return super.keyPressed(key, scanCode, modifiers);
            return true;
        }
        if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) {
            choose(key == GLFW.GLFW_KEY_0 ? 9 : key - GLFW.GLFW_KEY_1);
            return true;
        }
        if (super.keyPressed(key, scanCode, modifiers)) return true;
        if (Minecraft.getInstance().options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return false;
    }

    private static void click(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
