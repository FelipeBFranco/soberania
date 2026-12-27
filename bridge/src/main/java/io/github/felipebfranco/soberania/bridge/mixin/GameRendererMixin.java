package io.github.felipebfranco.soberania.bridge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.felipebfranco.soberania.bridge.shadow.Ghosts;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Predicate;

/** The crosshair goes through the player's own shadows. Sneaking with nothing behind it, it stops on the shadow. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @WrapOperation(method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"))
    private EntityHitResult soberania$aimThroughTheShadows(Entity viewer, Vec3 from, Vec3 to, AABB box, Predicate<Entity> pickable, double reach,
                                                           Operation<EntityHitResult> original, @Local(ordinal = 0) HitResult block) {
        if (!Ghosts.isAnyMine()) return original.call(viewer, from, to, box, pickable, reach);
        EntityHitResult behind = original.call(viewer, from, to, box, pickable.and(entity -> !Ghosts.isMine(entity)), reach);
        if (behind != null || block.getType() != HitResult.Type.MISS || !viewer.isShiftKeyDown()) return behind;
        return original.call(viewer, from, to, box, pickable, reach);
    }
}
