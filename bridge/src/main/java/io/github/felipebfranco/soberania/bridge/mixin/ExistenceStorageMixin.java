package io.github.felipebfranco.soberania.bridge.mixin;

import io.github.felipebfranco.soberania.bridge.compat.SoundEnergy;
import io.github.manasmods.tensura.storage.ep.ExistenceStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Takes any number from anybody, and saves it. */
@Mixin(value = ExistenceStorage.class, remap = false)
public abstract class ExistenceStorageMixin {
    @Shadow private double magicule;
    @Shadow private double aura;

    @ModifyVariable(method = "setMagicule", at = @At("HEAD"), argsOnly = true)
    private double soberania$soundMagicule(double amount) {
        return SoundEnergy.orElse(amount, magicule, "magicules");
    }

    @ModifyVariable(method = "setAura", at = @At("HEAD"), argsOnly = true)
    private double soberania$soundAura(double amount) {
        return SoundEnergy.orElse(amount, aura, "aura");
    }
}
