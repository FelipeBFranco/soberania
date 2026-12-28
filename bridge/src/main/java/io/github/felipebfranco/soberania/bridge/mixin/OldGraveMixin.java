package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The old GraveStone mod stays in the pack only so the graves already standing in a world still give their items back.
 * New deaths belong to Corail Tombstone: were both to act, the old one would copy the inventory and duplicate it.
 * Its record of the death is still written, as one more copy of what the player was carrying.
 */
@Pseudo
@Mixin(targets = "de.maxhenkel.gravestone.events.DeathEvents", remap = false)
public abstract class OldGraveMixin {
    @ModifyExpressionValue(method = "playerDeath", at = @At(value = "INVOKE", target = "Lde/maxhenkel/gravestone/events/DeathEvents;keepInventory(Lnet/minecraft/world/entity/player/Player;)Z"))
    private boolean soberania$leaveNewDeaths(boolean keepInventory) {
        return keepInventory || ModList.get().isLoaded("tombstone");
    }
}
