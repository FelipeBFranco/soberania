package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws an NPC as a player-shaped person with the skin its file names. */
public final class NpcRenderer extends HumanoidMobRenderer<SoberaniaNpc, PlayerModel<SoberaniaNpc>> {
    private static final double NAME_DISTANCE_SQR = 12 * 12;

    public NpcRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(SoberaniaNpc npc) {
        return ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "textures/entity/npc/" + npc.skin() + ".png");
    }

    @Override
    protected boolean shouldShowName(SoberaniaNpc npc) {
        return super.shouldShowName(npc) && entityRenderDispatcher.distanceToSqr(npc) < NAME_DISTANCE_SQR;
    }
}
