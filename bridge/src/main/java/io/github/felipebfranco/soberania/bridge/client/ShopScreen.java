package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.network.ShopPayload;
import io.github.felipebfranco.soberania.bridge.network.ShopTradePayload;
import io.github.felipebfranco.soberania.bridge.npc.NpcTexts;
import io.github.felipebfranco.soberania.bridge.npc.shop.Prices;
import io.github.felipebfranco.soberania.bridge.npc.shop.ShopCounter;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A stall of the capital: buying on one tab, selling on the other. Each line says what a lot is, what it costs in coins, how much is left for
 * today and, when selling, how much the player carries. In the dark iron, violet and gold of the empire.
 */
public final class ShopScreen extends Screen {
    private static final int GOLD = LegionScreen.GOLD, VIOLET = LegionScreen.VIOLET, PALE = LegionScreen.PALE, RED = LegionScreen.RED;
    private static final int FAINT = 0xFF8E82A6, AMBER = 0xFFFFA24A, GREEN = 0xFF7BE08A;
    private static final int BACK = 0xF2100D17, EDGE = 0xFF3A2A5E, WELL = 0xFF0A0810, CARD = 0xFF191324, CARD_LIT = 0xFF251A3B;
    private static final int PAD = 8, GAP = 3, ROW = 30, HEAD = 13, BUTTON = 13, TAB = 15, BAR = 3, FEW = 5;
    private static final int MESSAGE_MS = 5000;

    /** A heading, or up to {@code columns} goods side by side. */
    private record Row(String heading, List<Integer> goods) {
        int tall() {
            return goods.isEmpty() ? HEAD : ROW;
        }
    }

    private record Button(int x, int y, int width, Component text, boolean on, int line, int lots) {
        boolean holds(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + BUTTON;
        }
    }

    private ShopPayload shop;
    private boolean selling;
    private int left, top, panelWidth, panelHeight, listTop, listBottom, columns, cardWidth;
    private int scroll;
    private boolean dragging;
    private String wanted = "";
    private List<Row> rows = List.of();
    private final List<Button> buttons = new ArrayList<>();
    private long messageAt;

    private ShopScreen(ShopPayload shop) {
        super(Component.literal(NpcTexts.read(shop.speaker())));
        this.shop = shop;
        selling = shop.selling();
    }

    public static void receive(ShopPayload shop) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof ShopScreen open && open.shop.entityId() == shop.entityId()) open.update(shop);
        // Closed before the answer to the last trade came: it stays closed.
        else if (shop.note() == ShopPayload.Note.NONE) minecraft.setScreen(new ShopScreen(shop));
    }

    private void update(ShopPayload now) {
        boolean same = now.sells().size() == shop.sells().size() && now.buys().size() == shop.buys().size();
        shop = now;
        messageAt = Util.getMillis();
        // The lines keep their places while the player trades, or the mouse would end up on another one.
        if (!same) arrange();
    }

    private List<ShopPayload.Line> lines() {
        return selling ? shop.buys() : shop.sells();
    }

    @Override
    protected void init() {
        panelWidth = Math.min(width - 8, 430);
        panelHeight = Math.min(height - 8, 290);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        listTop = top + 42;
        listBottom = top + panelHeight - 17;
        int inside = panelWidth - 2 * PAD - BAR - 2;
        columns = inside >= 350 ? 2 : 1;
        cardWidth = (inside - (columns - 1) * GAP) / columns;

        int searchLeft = left + PAD + 2 * 76 + 8;
        EditBox search = new EditBox(font, searchLeft + 4, top + 27, left + panelWidth - PAD - searchLeft - 8, 10, text("procurar"));
        search.setBordered(false);
        search.setMaxLength(40);
        search.setTextColor(PALE);
        search.setHint(text("procurar").withColor(FAINT));
        search.setValue(wanted);
        search.setResponder(typed -> {
            wanted = typed;
            scroll = 0;
            arrange();
        });
        addRenderableWidget(search);
        arrange();
    }

    /** Groups in the order of the file. When selling, what the player carries comes first. */
    private void arrange() {
        String part = plain(wanted);
        List<Row> made = new ArrayList<>();
        List<Integer> carried = new ArrayList<>(), rest = new ArrayList<>();
        for (int i = 0; i < lines().size(); i++) {
            ShopPayload.Line line = lines().get(i);
            if (!part.isEmpty() && !plain(line.stack().getHoverName().getString()).contains(part) && !plain(line.group()).contains(part)) continue;
            (selling && owned(line.stack()) >= line.stack().getCount() ? carried : rest).add(i);
        }
        if (!carried.isEmpty()) addGroup(made, text("voce_tem").getString(), carried);
        int from = 0;
        for (int i = 1; i <= rest.size(); i++) {
            if (i < rest.size() && lines().get(rest.get(i)).group().equals(lines().get(rest.get(from)).group())) continue;
            addGroup(made, lines().get(rest.get(from)).group(), rest.subList(from, i));
            from = i;
        }
        rows = made;
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    private void addGroup(List<Row> made, String heading, List<Integer> goods) {
        if (!heading.isEmpty()) made.add(new Row(heading, List.of()));
        for (int i = 0; i < goods.size(); i += columns) made.add(new Row("", List.copyOf(goods.subList(i, Math.min(goods.size(), i + columns)))));
    }

    private static String plain(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("soberania_bridge.loja." + key, args);
    }

    private int owned(ItemStack kind) {
        int count = 0;
        if (minecraft == null || minecraft.player == null) return 0;
        for (ItemStack stack : minecraft.player.getInventory().items) if (ItemStack.isSameItemSameComponents(stack, kind)) count += stack.getCount();
        return count;
    }

    private int money() {
        int[] coins = Prices.coins(0);
        for (int i = 0; i < coins.length; i++) coins[i] = owned(new ItemStack(ShopCounter.coin(i)));
        return (int) Math.min(Integer.MAX_VALUE, Prices.worth(coins));
    }

    private int maxScroll() {
        return Math.max(0, rows.stream().mapToInt(Row::tall).sum() - (listBottom - listTop));
    }

    // Drawing.

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xA0000000);
        frame(graphics, left, top, panelWidth, panelHeight, BACK, EDGE);
        graphics.fill(left + 1, top + 1, left + panelWidth - 1, top + 2, GOLD);
        int searchLeft = left + PAD + 2 * 76 + 8;
        graphics.fill(searchLeft, top + 24, left + panelWidth - PAD, top + 24 + TAB, WELL);
        graphics.fill(left + PAD, listTop, left + panelWidth - PAD, listBottom, WELL);
    }

    private static void frame(GuiGraphics graphics, int x, int y, int width, int height, int fill, int edge) {
        graphics.fill(x, y, x + width, y + height, edge);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, fill);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        buttons.clear();
        graphics.drawString(font, title, left + PAD, top + 9, GOLD, true);
        int money = money();
        int wide = coinsWidth(money);
        drawCoins(graphics, money, left + panelWidth - PAD - wide, top + 9, PALE);
        Component mine = text("suas_moedas");
        graphics.drawString(font, mine, left + panelWidth - PAD - wide - 4 - font.width(mine), top + 9, FAINT, false);
        drawTab(graphics, 0, "comprar", !selling, !shop.sells().isEmpty(), mouseX, mouseY);
        drawTab(graphics, 1, "vender", selling, !shop.buys().isEmpty(), mouseX, mouseY);

        ShopPayload.Line hovered = null;
        graphics.enableScissor(left + PAD, listTop, left + panelWidth - PAD, listBottom);
        int y = listTop - scroll;
        for (Row row : rows) {
            if (y + row.tall() > listTop && y < listBottom) {
                if (row.goods.isEmpty()) {
                    graphics.drawString(font, row.heading, left + PAD + 4, y + 3, VIOLET, false);
                    graphics.fill(left + PAD + 8 + font.width(row.heading), y + 7, left + panelWidth - PAD - BAR - 3, y + 8, EDGE);
                }
                for (int i = 0; i < row.goods.size(); i++) {
                    ShopPayload.Line pointed = drawCard(graphics, row.goods.get(i), left + PAD + i * (cardWidth + GAP), y, money, mouseX, mouseY);
                    if (pointed != null) hovered = pointed;
                }
            }
            y += row.tall();
        }
        graphics.disableScissor();
        if (rows.isEmpty()) graphics.drawString(font, text("nada_encontrado"), left + PAD + 6, listTop + 6, FAINT, false);
        drawBar(graphics);
        drawFoot(graphics);
        if (hovered != null) drawTip(graphics, hovered, mouseX, mouseY);
    }

    private void drawTab(GuiGraphics graphics, int place, String name, boolean chosen, boolean any, int mouseX, int mouseY) {
        int x = left + PAD + place * 76, y = top + 24;
        boolean lit = any && !chosen && inTab(place, mouseX, mouseY);
        frame(graphics, x, y, 73, TAB, chosen ? 0xFF2E1D52 : lit ? CARD_LIT : CARD, chosen ? GOLD : EDGE);
        Component label = text(name);
        graphics.drawString(font, label, x + (73 - font.width(label)) / 2, y + 4, chosen ? GOLD : any ? PALE : 0xFF4A4358, false);
    }

    private boolean inTab(int place, double mouseX, double mouseY) {
        int x = left + PAD + place * 76;
        return mouseX >= x && mouseX < x + 73 && mouseY >= top + 24 && mouseY < top + 24 + TAB;
    }

    /** Returns the line when the mouse is on its item. */
    @Nullable
    private ShopPayload.Line drawCard(GuiGraphics graphics, int index, int x, int y, int money, int mouseX, int mouseY) {
        ShopPayload.Line line = lines().get(index);
        int lot = line.stack().getCount(), owned = selling ? owned(line.stack()) : 0;
        boolean open = line.left() > 0;
        boolean can = open && (selling ? owned >= lot && shop.till().left() >= line.now() : money >= line.now());
        boolean inList = mouseY >= listTop && mouseY < listBottom;
        boolean over = inList && mouseX >= x && mouseX < x + cardWidth && mouseY >= y && mouseY < y + ROW - 2;
        frame(graphics, x, y, cardWidth, ROW - 2, over ? CARD_LIT : CARD, over ? VIOLET : EDGE);
        graphics.fill(x + 3, y + 4, x + 23, y + 24, WELL);
        graphics.renderItem(line.stack(), x + 5, y + 6);
        graphics.renderItemDecorations(font, line.stack(), x + 5, y + 6);

        int buttonsWide = selling ? 24 + 2 + 32 : 24 + 2 + 24, right = x + cardWidth - 3;
        int by = y + (ROW - 2 - BUTTON) / 2;
        drawButton(graphics, new Button(right - buttonsWide, by, 24, Component.literal("1"), can, index, 1), mouseX, mouseY, inList);
        drawButton(graphics, new Button(right - (selling ? 32 : 24), by, selling ? 32 : 24, selling ? text("tudo") : Component.literal(String.valueOf(FEW)), can, index,
            selling ? 999 : FEW), mouseX, mouseY, inList);

        int textLeft = x + 27, room = right - buttonsWide - 4 - textLeft;
        String name = line.stack().getHoverName().getString();
        if (font.width(name) > room) name = font.plainSubstrByWidth(name, room - 4) + "…";
        graphics.drawString(font, name, textLeft, y + 4, open ? PALE : FAINT, false);

        int priceColor = !open ? FAINT : !selling ? money >= line.now() ? GOLD : RED : line.now() == line.full() ? GOLD : line.now() * 100 >= line.full() * 60 ? AMBER : RED;
        int after = textLeft + drawCoins(graphics, open ? line.now() : line.full(), textLeft, y + 15, priceColor) + 5;
        Component state = !open ? text(selling ? "cheio_por_hoje" : "volta_amanha") : selling ? text("voce_leva", owned) : text("restam", line.left());
        String shown = font.plainSubstrByWidth(state.getString(), Math.max(0, textLeft + room - after));
        graphics.drawString(font, shown, after, y + 15, open && selling && owned >= lot ? GREEN : FAINT, false);
        if (!can && open) graphics.fill(x + 1, y + 1, x + 24, y + ROW - 3, 0x70100D17);
        return over && mouseX < x + 25 ? line : null;
    }

    private void drawButton(GuiGraphics graphics, Button button, int mouseX, int mouseY, boolean inList) {
        boolean lit = button.on && inList && button.holds(mouseX, mouseY);
        frame(graphics, button.x, button.y, button.width, BUTTON, lit ? 0xFF4A2E80 : button.on ? 0xFF2E1D52 : 0xFF14101C, lit ? GOLD : button.on ? VIOLET : EDGE);
        graphics.drawString(font, button.text, button.x + (button.width - font.width(button.text)) / 2, button.y + 3, lit ? GOLD : button.on ? PALE : 0xFF4A4358, false);
        if (button.on) buttons.add(button);
    }

    private void drawBar(GuiGraphics graphics) {
        int max = maxScroll();
        if (max == 0) return;
        int tall = listBottom - listTop, thumb = Math.max(14, tall * tall / (tall + max));
        int y = listTop + (tall - thumb) * scroll / max, x = left + panelWidth - PAD - BAR;
        graphics.fill(x, listTop, x + BAR, listBottom, 0xFF06040B);
        graphics.fill(x, y, x + BAR, y + thumb, dragging ? GOLD : VIOLET);
    }

    /** On the left, what came of the last trade or, for a while without one, how this works. On the right, when the day turns. */
    private void drawFoot(GuiGraphics graphics) {
        int y = top + panelHeight - 13;
        int minutes = Math.max(1, Mth.ceil(shop.till().renews() / 1200F));
        Component renews = text("renova", minutes);
        graphics.drawString(font, renews, left + panelWidth - PAD - font.width(renews), y, FAINT, false);
        int x = left + PAD;
        if (shop.note() != ShopPayload.Note.NONE && Util.getMillis() - messageAt < MESSAGE_MS) {
            boolean good = shop.note() == ShopPayload.Note.BOUGHT || shop.note() == ShopPayload.Note.SOLD;
            Component said = text("nota." + shop.note().name().toLowerCase(Locale.ROOT));
            graphics.drawString(font, said, x, y, good ? GREEN : RED, false);
            if (good) x += font.width(said) + 4 + drawCoins(graphics, shop.coins(), x + font.width(said) + 4, y, GREEN);
            if (shop.spilled()) graphics.drawString(font, text("caiu"), x + 2, y, AMBER, false);
        } else if (selling) {
            Component pays = text("ainda_paga");
            graphics.drawString(font, pays, x, y, FAINT, false);
            drawCoins(graphics, shop.till().left(), x + font.width(pays) + 4, y, shop.till().left() * 5 < shop.till().whole() ? RED : GOLD);
        }
    }

    private void drawTip(GuiGraphics graphics, ShopPayload.Line line, int mouseX, int mouseY) {
        List<Component> tip = new ArrayList<>(getTooltipFromItem(Minecraft.getInstance(), line.stack()));
        if (selling && line.left() > 0) {
            tip.add(text(line.left() > line.same() ? "dica.cai" : "dica.ultimos", line.same() * line.stack().getCount(), line.left() * line.stack().getCount()).withColor(AMBER));
        } else if (selling) {
            tip.add(text("dica.cheio").withColor(AMBER));
        }
        graphics.renderComponentTooltip(font, tip, mouseX, mouseY);
    }

    /** An amount as coins, biggest first. Returns the width. */
    private int drawCoins(GuiGraphics graphics, int amount, int x, int y, int color) {
        int[] coins = Prices.coins(amount);
        int start = x;
        for (int i = coins.length - 1; i >= 0; i--) {
            if (coins[i] == 0 && (i > 0 || amount > 0)) continue;
            String count = String.valueOf(coins[i]);
            graphics.drawString(font, count, x, y, color, false);
            x += font.width(count) + 1;
            graphics.pose().pushPose();
            graphics.pose().translate(x, y - 1, 0);
            graphics.pose().scale(0.6F, 0.6F, 1);
            graphics.renderFakeItem(new ItemStack(ShopCounter.coin(i)), 0, 0);
            graphics.pose().popPose();
            x += 13;
        }
        return x - start;
    }

    private int coinsWidth(int amount) {
        int[] coins = Prices.coins(amount);
        int wide = 0;
        for (int i = 0; i < coins.length; i++) if (coins[i] > 0 || i == 0 && amount == 0) wide += font.width(String.valueOf(coins[i])) + 14;
        return wide;
    }

    // Mouse and keys.

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int tab = 0; tab < 2; tab++) {
                boolean toSell = tab == 1;
                if (inTab(tab, mouseX, mouseY) && toSell != selling && !(toSell ? shop.buys() : shop.sells()).isEmpty()) {
                    selling = toSell;
                    scroll = 0;
                    arrange();
                    click();
                    return true;
                }
            }
            if (maxScroll() > 0 && mouseX >= left + panelWidth - PAD - BAR - 3 && mouseX < left + panelWidth - PAD + 2 && mouseY >= listTop && mouseY < listBottom) {
                dragging = true;
                return true;
            }
            if (mouseY >= listTop && mouseY < listBottom) {
                for (Button each : buttons) {
                    if (!each.holds(mouseX, mouseY)) continue;
                    PacketDistributor.sendToServer(new ShopTradePayload(shop.entityId(), selling, each.line, each.lots));
                    click();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double moveX, double moveY) {
        if (!dragging) return super.mouseDragged(mouseX, mouseY, button, moveX, moveY);
        scroll = Mth.clamp((int) ((mouseY - listTop) / (listBottom - listTop) * maxScroll()), 0, maxScroll());
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double sideways, double up) {
        scroll = Mth.clamp(scroll - (int) (up * ROW), 0, maxScroll());
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (super.keyPressed(key, scanCode, modifiers)) return true;
        // Typing in the search box must not close the stall.
        if (minecraft != null && !(getFocused() instanceof EditBox box && box.isFocused()) && minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return false;
    }

    private void click() {
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2F));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
