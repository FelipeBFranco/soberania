package io.github.felipebfranco.soberania.bridge.client;

import io.github.felipebfranco.soberania.bridge.SoberaniaContent;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Whoever carries the arcane rifle holds it with both hands across the chest, pointed down. The arms do not sway, so the hands stay on it. */
final class GuardPose extends PlayerModel<SoberaniaNpc> {
    /** Degrees around x, y and z. tools/capital/fuzil_arcano.py reads them to place the rifle: run it after a change. */
    private static final float[] RIGHT_ARM = {-50F, -17F, 0F};
    private static final float[] LEFT_ARM = {-41F, 21F, 0F};

    GuardPose(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(SoberaniaNpc npc, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        super.setupAnim(npc, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        if (!npc.getMainHandItem().is(SoberaniaContent.ARCANE_RIFLE.get())) return;
        turn(rightArm, RIGHT_ARM);
        turn(leftArm, LEFT_ARM);
        rightSleeve.copyFrom(rightArm);
        leftSleeve.copyFrom(leftArm);
    }

    private static void turn(ModelPart arm, float[] degrees) {
        arm.setRotation(degrees[0] * Mth.DEG_TO_RAD, degrees[1] * Mth.DEG_TO_RAD, degrees[2] * Mth.DEG_TO_RAD);
    }
}
