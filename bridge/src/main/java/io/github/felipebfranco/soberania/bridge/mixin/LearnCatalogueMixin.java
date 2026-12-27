package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.felipebfranco.soberania.bridge.compat.FreeLearning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** The Great Sage's list still knows what each ability would cost, and shows it. */
@Pseudo
@Mixin(targets = "dev.dedek.greatsage.client.SkillCatalogue", remap = false)
public abstract class LearnCatalogueMixin {
    @ModifyReturnValue(method = "formatCost", at = @At("RETURN"), require = 0)
    private static String soberania$showNoPrice(String price) {
        return FreeLearning.isOn() ? "0 MP" : price;
    }
}
