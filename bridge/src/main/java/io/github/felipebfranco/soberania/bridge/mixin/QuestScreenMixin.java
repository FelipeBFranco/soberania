package io.github.felipebfranco.soberania.bridge.mixin;

import dev.ftb.mods.ftbquests.client.gui.quests.QuestPanel;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.Chapter;
import io.github.felipebfranco.soberania.bridge.client.QuestPage;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FTB Quests opens every chapter in the middle of its page. Ours read like a page: a big one opens at its top left corner. */
@Mixin(value = QuestScreen.class, remap = false)
public abstract class QuestScreenMixin {
    @Shadow @Final public QuestPanel questPanel;
    @Shadow double scrollWidth;
    @Shadow double scrollHeight;

    @Inject(method = "selectChapter", at = @At(value = "INVOKE", target = "Ldev/ftb/mods/ftbquests/client/gui/quests/QuestPanel;resetScroll()V", shift = At.Shift.AFTER), remap = false, require = 0)
    private void soberania$openAtTheStart(@Nullable Chapter chapter, CallbackInfo info) {
        if (chapter == null || !(questPanel instanceof QuestPanelAccessor page)) return;
        double x = QuestPage.center(page.soberania$minX(), page.soberania$maxX(), questPanel.width, scrollWidth, 40);
        double y = QuestPage.center(page.soberania$minY(), page.soberania$maxY(), questPanel.height, scrollHeight, 30);
        if (Double.isFinite(x) && Double.isFinite(y)) questPanel.scrollTo(x, y);
    }
}
