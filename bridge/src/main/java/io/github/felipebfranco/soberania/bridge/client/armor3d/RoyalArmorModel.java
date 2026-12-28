package io.github.felipebfranco.soberania.bridge.client.armor3d;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.felipebfranco.soberania.bridge.client.armor3d.ArmorMotion.Moment;
import io.github.felipebfranco.soberania.bridge.client.armor3d.ArmorShape.Piece;
import io.github.felipebfranco.soberania.bridge.tiers.RoyalMetal;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.LivingEntity;

/**
 * One piece of armor over any body the game dresses. It copies the pose the game already gave to the limbs, so that every way of standing,
 * every size and every mod that moves the body come for free. The game draws it once per layer of the material: first the metal, then only
 * what shines, at full light.
 */
final class RoyalArmorModel extends HumanoidModel<LivingEntity> {
    private final ArmorShape shape;
    private final int metal;
    private Moment now = Moment.STILL;
    private boolean shining;

    RoyalArmorModel(RoyalMetal metal, String slot) {
        this(ArmorShape.of(metal.id, slot), metal.ordinal());
    }

    private RoyalArmorModel(ArmorShape shape, int metal) {
        super(shape.root());
        this.shape = shape;
        this.metal = metal;
    }

    /** Back to how it was made, for whoever draws it without saying how the body moves. */
    void rest() {
        shining = false;
        move(Moment.STILL);
    }

    void move(Moment moment) {
        now = moment;
        setAllVisible(true);
        for (Piece piece : shape.pieces()) ArmorMotion.pose(piece, this, moment);
    }

    /** The next pass is that of the light. */
    void shine(boolean yes) {
        shining = yes;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        if (!shining) {
            super.renderToBuffer(pose, buffer, light, overlay, color);
            return;
        }
        shining = false;
        VertexConsumer shadeless = new Shadeless(buffer);
        for (Piece piece : shape.pieces()) {
            if (piece.light() == null || !piece.part().visible || piece.inside() != null && !piece.inside().part().visible) continue;
            pose.pushPose();
            if (young) shrink(pose, piece.limb().equals("head"));
            limb(piece.limb()).translateAndRotate(pose);
            if (piece.inside() != null) piece.inside().part().translateAndRotate(pose);
            piece.part().translateAndRotate(pose);
            int strength = FastColor.as8BitChannel(ArmorMotion.light(metal, piece.phase(), now));
            piece.light().render(pose, shadeless, LightTexture.FULL_BRIGHT, overlay, FastColor.ARGB32.color(255, strength, strength, strength));
            pose.popPose();
        }
    }

    /** The same the game does with the young. */
    private static void shrink(PoseStack pose, boolean head) {
        float size = head ? 0.75F : 0.5F;
        pose.scale(size, size, size);
        pose.translate(0, head ? 1 : 1.5F, 0);
    }

    private ModelPart limb(String name) {
        return switch (name) {
            case "head" -> head;
            case "right_arm" -> rightArm;
            case "left_arm" -> leftArm;
            case "right_leg" -> rightLeg;
            case "left_leg" -> leftLeg;
            default -> body;
        };
    }
}
