package io.github.felipebfranco.soberania.bridge.client;

import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import net.minecraft.client.Minecraft;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    /** Draws a vassal citizen as the monster it was. */
    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        if (!(event.getEntity() instanceof AbstractEntityCitizen citizen)) return;
        LivingEntity standIn = ClientVassals.standInFor(citizen);
        if (standIn == null) return;

        float partialTick = event.getPartialTick();
        ClientVassals.mirror(citizen, standIn);
        EntityRenderer<? super LivingEntity> renderer = ClientVassals.minecraft().getEntityRenderDispatcher().getRenderer(standIn);
        event.getPoseStack().pushPose();
        undoCitizenHeight(event.getPoseStack(), citizen);
        try {
            renderer.render(standIn, Mth.lerp(partialTick, citizen.yRotO, citizen.getYRot()), partialTick,
                event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
            event.setCanceled(true);
        } catch (RuntimeException e) {
            ClientVassals.markBroken(citizen.getId(), e);
        } finally {
            event.getPoseStack().popPose();
        }
    }

    /** RenderBipedCitizen stretches the pose by the citizen's random height before this event; the monster keeps its own size. */
    private static void undoCitizenHeight(PoseStack pose, AbstractEntityCitizen citizen) {
        if (citizen.getCitizenDataView() == null) return;
        float height = (float) citizen.getCitizenDataView().getHeightModifier();
        if (height > 0) pose.scale(1, 1 / height, 1);
    }

    @SubscribeEvent
    public static void onLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof AbstractEntityCitizen citizen) {
            ClientVassals.forget(citizen.getId());
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientVassals.clear();
        ClientWaypoints.clear();
        DharmaWheels.clear();
        ClientLegion.clear();
        ShadowScenes.clear();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientWaypoints.flush();
        DharmaWheels.tick();
        ClientLegion.tick();
        ShadowScenes.tick();
    }

    /** Motes of mana off the emperor's weapon. */
    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof SoberaniaNpc npc && npc.level().isClientSide && npc.isEnthroned()) EmperorModel.DISASSEMBLER.shed(npc);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity().level().isClientSide() && event.getEntity() == Minecraft.getInstance().player) LegionHud.stir();
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) ShadowScenes.draw(event);
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Post event) {
        DharmaWheels.drawFlash(event);
    }
}
