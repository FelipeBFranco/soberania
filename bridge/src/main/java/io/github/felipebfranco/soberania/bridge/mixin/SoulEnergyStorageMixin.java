package io.github.felipebfranco.soberania.bridge.mixin;

import io.github.felipebfranco.soberania.bridge.compat.SoundEnergy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The same as {@link ExistenceStorageMixin}, for Mysticism's soul energy. */
@Pseudo
@Mixin(targets = "io.github.Memoires.mysticism.storage.soulEnergy.SoulEnergyStorage", remap = false)
public abstract class SoulEnergyStorageMixin {
    @Shadow private double soulEnergy;

    @ModifyVariable(method = "setSoulEnergy", at = @At("HEAD"), argsOnly = true)
    private double soberania$soundTotal(double amount) {
        return SoundEnergy.orElse(amount, soulEnergy, "soul energy");
    }

    @ModifyVariable(method = {"reduceSoulEnergy", "increaseSoulEnergy"}, at = @At("HEAD"), argsOnly = true)
    private double soberania$soundChange(double amount) {
        return SoundEnergy.orElse(amount, 0, "a change of soul energy");
    }
}
