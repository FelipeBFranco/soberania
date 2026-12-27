package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.network.DialogueChoicePayload;
import io.github.felipebfranco.soberania.bridge.network.DialoguePayload;
import io.github.felipebfranco.soberania.bridge.npc.NpcTexts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** A conversation with an NPC: parchment at the bottom of the screen, answers below the text. Keys 1 to 9 pick an answer. */
public final class DialogueScreen extends Screen {
    private static final int MAX_WIDTH = 340;
    private static final int PADDING = 10;
    private static final int OPTION_HEIGHT = 18;
    private static final int PARCHMENT = 0xF2EAD9B0;
    private static final int BORDER = 0xFF5A3E1B;
    private static final int INK = 0xFF2E2010;
    private static final int TITLE = 0xFF7A1F12;

    private final DialoguePayload talk;
    private List<FormattedCharSequence> lines = List.of();
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;

    private DialogueScreen(DialoguePayload talk) {
        super(Component.literal(NpcTexts.read(talk.speaker())));
        this.talk = talk;
    }

    public static void receive(DialoguePayload talk) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!talk.options().isEmpty()) minecraft.setScreen(new DialogueScreen(talk));
        else if (minecraft.screen instanceof DialogueScreen) minecraft.setScreen(null);
    }

    @Override
    protected void init() {
        panelWidth = Math.min(MAX_WIDTH, width - 20);
        lines = font.split(Component.literal(NpcTexts.read(talk.text())), panelWidth - 2 * PADDING);
        int textHeight = lines.size() * (font.lineHeight + 1);
        panelHeight = PADDING + font.lineHeight + 6 + textHeight + 8 + talk.options().size() * (OPTION_HEIGHT + 2) + PADDING - 2;
        left = (width - panelWidth) / 2;
        top = Math.max(4, height - panelHeight - 40);
        int y = top + panelHeight - PADDING + 2 - talk.options().size() * (OPTION_HEIGHT + 2);
        for (int i = 0; i < talk.options().size(); i++) {
            int option = i;
            addRenderableWidget(Button.builder(Component.literal((i + 1) + ". " + NpcTexts.read(talk.options().get(i))), b -> choose(option))
                .bounds(left + PADDING, y, panelWidth - 2 * PADDING, OPTION_HEIGHT).build());
            y += OPTION_HEIGHT + 2;
        }
    }

    private void choose(int option) {
        PacketDistributor.sendToServer(new DialogueChoicePayload(talk.entityId(), option));
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        int option = key - GLFW.GLFW_KEY_1;
        if (option >= 0 && option < Math.min(9, talk.options().size())) {
            choose(option);
            return true;
        }
        if (minecraft != null && minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(left - 1, top - 1, left + panelWidth + 1, top + panelHeight + 1, BORDER);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PARCHMENT);
        graphics.drawString(font, title, left + PADDING, top + PADDING, TITLE, false);
        int y = top + PADDING + font.lineHeight + 2;
        graphics.fill(left + PADDING, y, left + panelWidth - PADDING, y + 1, BORDER);
        y += 4;
        for (FormattedCharSequence line : lines) {
            graphics.drawString(font, line, left + PADDING, y, INK, false);
            y += font.lineHeight + 1;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
