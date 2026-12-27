package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.felipebfranco.soberania.bridge.adaptability.Absorption;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Tensura cuts the health of every creature at 10,000. Whoever absorbed goes past it, on both sides, since the modifier travels to
 * the client; bosses keep their cut. This runs only when a value is worked out again, and does something only when it was cut.
 */
@Mixin(AttributeInstance.class)
public abstract class AttributeInstanceMixin {
    @WrapOperation(method = "calculateValue", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/attributes/Attribute;sanitizeValue(D)D"))
    private double soberania$absorbedGoesPast(Attribute attribute, double value, Operation<Double> original) {
        double cut = original.call(attribute, value);
        return value > cut ? Absorption.pastTheCut((AttributeInstance) (Object) this, value, cut) : cut;
    }
}
