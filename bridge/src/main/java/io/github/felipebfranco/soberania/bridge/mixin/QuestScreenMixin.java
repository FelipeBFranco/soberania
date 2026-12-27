package io.github.felipebfranco.soberania.bridge.mixin;

import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.Chapter;
import dev.ftb.mods.ftbquests.quest.Movable;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FTB Quests goes to where a chapter starts only the first time the book is opened. Every other chapter would open in the middle of the page. */
@Mixin(value = QuestScreen.class, remap = false)
public abstract class QuestScreenMixin {
    @Shadow
    public abstract void scrollTo(Movable movable);

    @Inject(method = "selectChapter", at = @At(value = "INVOKE", target = "Ldev/ftb/mods/ftbquests/client/gui/quests/QuestPanel;resetScroll()V", shift = At.Shift.AFTER), remap = false, require = 0)
    private void soberania$openAtTheStart(@Nullable Chapter chapter, CallbackInfo info) {
        if (chapter != null) chapter.getAutofocus().ifPresent(this::scrollTo);
    }
}
