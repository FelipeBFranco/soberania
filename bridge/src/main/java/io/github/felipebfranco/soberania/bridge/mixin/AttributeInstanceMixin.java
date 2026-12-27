package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.felipebfranco.soberania.bridge.adaptability.Absorption;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Tensura cuts the health of every creature at 10,000. Whoever absorbed goes past it, on both sides, since the modifier travels to
 * the client; bosses keep their cut. This runs only when a value is worked out again, and does something only when it was cut.
 * It comes last, because Astral Sorcery takes the result and cuts it once more. No local variable here: it would clash with theirs.
 */
@Mixin(value = AttributeInstance.class, priority = 2000)
public abstract class AttributeInstanceMixin {
    @ModifyReturnValue(method = "calculateValue", at = @At("RETURN"))
    private double soberania$absorbedGoesPast(double value) {
        return Absorption.pastTheCut((AttributeInstance) (Object) this, value);
    }
}
