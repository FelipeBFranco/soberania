package io.github.felipebfranco.soberania.bridge.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * The race, ability, awakening and spirit tasks of Tensura FTB only check themselves when the player clicks them in the quest book.
 * This gives them the same automatic check FTB Quests offers to every task (the existence value task of the same mod already uses it).
 */
@Pseudo
@Mixin(targets = {
    "io.github.manasmods.tensura_ftb.tasks.RaceTask",
    "io.github.manasmods.tensura_ftb.tasks.AbilityTask",
    "io.github.manasmods.tensura_ftb.tasks.AwakeningTask",
    "io.github.manasmods.tensura_ftb.tasks.SpiritTask"
}, remap = false)
public abstract class TensuraQuestTasksMixin {
    /** Overrides {@code Task.autoSubmitOnPlayerTick}: ticks between checks. */
    public int autoSubmitOnPlayerTick() {
        return 40;
    }
}
