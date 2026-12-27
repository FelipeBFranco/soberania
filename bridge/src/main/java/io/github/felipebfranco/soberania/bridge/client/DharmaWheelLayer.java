package io.github.felipebfranco.soberania.bridge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.felipebfranco.soberania.bridge.compat.AdaptabilityWatch;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;

/** The wheel of the dharma that floats over whoever has the skill Adaptability, as a part of the body. */
public final class DharmaWheelLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** From the neck to the middle of the wheel, in blocks. The head is half a block tall, and a helmet a bit more. */
    static final float ABOVE_NECK = 13.5F / 16;
    /** Leans back: the top is seen from behind, and the bottom by whoever looks up at it from the front. */
    static final float TILT = -9;

    private static final float BOB = 0.4F / 16;
    static final int LIT = 0xFFFFFFFF;
    /** The skill is turned off. */
    private static final int DIM = 0xFF858585;

    private final DharmaWheelModel wheel;

    public DharmaWheelLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, DharmaWheelModel wheel) {
        super(parent);
        this.wheel = wheel;
    }

    /** Spectators have no layers at all. */
    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float age, float headYaw, float headPitch) {
        if (player.isInvisible()) return;
        ManasSkillInstance skill = AdaptabilityWatch.skillOf(player);
        if (skill == null) return;

        // Follows where the head is, not where it looks.
        ModelPart head = getParentModel().head;
        pose.pushPose();
        hover(pose, head, age);
        DharmaWheels.draw(wheel, pose, buffers, player.getId(), partialTick, light, skill.isToggled() ? LIT : DIM);
        pose.popPose();
    }

    static void hover(PoseStack pose, ModelPart head, float age) {
        pose.translate(head.x / 16, head.y / 16 - ABOVE_NECK + BOB * Mth.sin(age * 0.06F), head.z / 16);
        pose.mulPose(Axis.XP.rotationDegrees(TILT + 1.5F * Mth.sin(age * 0.041F)));
    }
}
