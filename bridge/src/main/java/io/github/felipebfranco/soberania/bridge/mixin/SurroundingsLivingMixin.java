package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.felipebfranco.soberania.bridge.adaptability.Place;
import io.github.felipebfranco.soberania.bridge.adaptability.Surroundings;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * In lava, whoever is adapted moves by the rules of firm ground: walks on the bottom at full speed, jumps, and climbs while the jump is
 * held. Runs on the player's computer, which is the one that moves the player, and also on the server.
 */
@Mixin(LivingEntity.class)
public abstract class SurroundingsLivingMixin {
    @Shadow
    private int noJumpDelay;

    @Shadow
    public abstract void jumpFromGround();

    @ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isInLava()Z"))
    private boolean soberania$walkInLava(boolean inLava) {
        return inLava && !Surroundings.isAdapted((LivingEntity) (Object) this, Place.LAVA);
    }

    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;jumpInFluid(Lnet/neoforged/neoforge/fluids/FluidType;)V"))
    private void soberania$jumpInLava(LivingEntity self, FluidType fluid, Operation<Void> original) {
        if (fluid != NeoForgeMod.LAVA_TYPE.value() || !Surroundings.isAdapted(self, Place.LAVA)) {
            original.call(self, fluid);
        } else if (self.onGround()) {
            if (noJumpDelay > 0) return;
            jumpFromGround();
            noJumpDelay = 10;
        } else {
            Vec3 speed = self.getDeltaMovement();
            self.setDeltaMovement(speed.x, Surroundings.climbInLava(speed.y), speed.z);
        }
    }

    @ModifyReturnValue(method = "canFreeze", at = @At("RETURN"))
    private boolean soberania$coldIsKnown(boolean freezes) {
        return freezes && !Surroundings.isAdapted((LivingEntity) (Object) this, Place.COLD);
    }
}
