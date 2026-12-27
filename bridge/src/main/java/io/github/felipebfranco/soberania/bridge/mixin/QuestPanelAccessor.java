package io.github.felipebfranco.soberania.bridge.mixin;

import dev.ftb.mods.ftbquests.client.gui.quests.QuestPanel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The page of the open chapter, in quest units, with the empty space the mod leaves around it. */
@Mixin(value = QuestPanel.class, remap = false)
public interface QuestPanelAccessor {
    @Accessor("questMinX") double soberania$minX();
    @Accessor("questMinY") double soberania$minY();
    @Accessor("questMaxX") double soberania$maxX();
    @Accessor("questMaxY") double soberania$maxY();
}
