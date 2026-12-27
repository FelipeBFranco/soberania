package io.github.felipebfranco.soberania.bridge.client.armor3d;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.tiers.CrownPowers;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/** Whoever kneels before a crown bends forward and down, whatever its body is like. */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID, value = Dist.CLIENT)
final class KneelPose {
    private static final float DOWN = 0.12F, UP = 0.08F;
    private static final float BOW = 24, SHORTER = 0.3F;

    /** How far down each one is: in the last tick and now. */
    private static final Int2ObjectMap<float[]> BOWED = new Int2ObjectOpenHashMap<>();

    private KneelPose() {}

    static void clear() {
        BOWED.clear();
    }

    static void tick(ClientLevel level) {
        if (ClientMetalPowers.isAnySurging()) {
            for (Entity entity : level.entitiesForRendering()) if (entity instanceof LivingEntity body && kneels(body)) BOWED.computeIfAbsent(body.getId(), id -> new float[2]);
        }
        if (BOWED.isEmpty()) return;
        BOWED.int2ObjectEntrySet().removeIf(entry -> {
            float[] far = entry.getValue();
            far[0] = far[1];
            far[1] = Mth.clamp(far[1] + (level.getEntity(entry.getIntKey()) instanceof LivingEntity body && kneels(body) ? DOWN : -UP), 0, 1);
            return far[1] <= 0;
        });
    }

    private static boolean kneels(LivingEntity body) {
        AttributeInstance speed = body.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(CrownPowers.KNEELS);
    }

    @SubscribeEvent
    public static void onRender(RenderLivingEvent.Pre<?, ?> event) {
        float[] far = BOWED.isEmpty() ? null : BOWED.get(event.getEntity().getId());
        if (far == null) return;
        float down = Mth.lerp(event.getPartialTick(), far[0], far[1]);
        down = down * down * (3 - 2 * down);
        PoseStack pose = event.getPoseStack();
        float turn = 180 - Mth.rotLerp(event.getPartialTick(), event.getEntity().yBodyRotO, event.getEntity().yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.mulPose(Axis.XP.rotationDegrees(-BOW * down));
        pose.mulPose(Axis.YP.rotationDegrees(-turn));
        pose.scale(1, 1 - SHORTER * down, 1);
    }
}
