package io.github.felipebfranco.soberania.bridge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/**
 * The wheel of the dharma: a hub, eight spokes, a rim and eight points, lying flat around the vertical axis. Sizes are in model pixels
 * (16 to a block); from point to point it is 19. The texture is drawn by {@code arte/gerar_roda.py}, which has the same boxes.
 */
public final class DharmaWheelModel {
    private static final String AXLE = "axle";
    private static final String WHEEL = "wheel";
    private static final int SPOKES = 8;
    private static final int RIM_PIECES = SPOKES * 2;
    private static final float RIM_OUTER = 7;
    /** The outer corners of neighbouring pieces meet. */
    private static final float RIM_PIECE = 2 * RIM_OUTER * (float) Math.tan(Math.PI / RIM_PIECES);

    /** Stays still: the hub does not look the same after a turn of one spoke, and the rest does. */
    private final ModelPart axle;
    private final ModelPart wheel;

    public DharmaWheelModel(ModelPart root) {
        axle = root.getChild(AXLE);
        wheel = root.getChild(WHEEL);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition axle = mesh.getRoot().addOrReplaceChild(AXLE, CubeListBuilder.create()
            .texOffs(24, 0).addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3)
            .texOffs(36, 0).addBox(-1, -2.25F, -1, 2, 4.5F, 2), PartPose.ZERO);
        // The same cube once more, turned, makes the hub eight-sided. A little lower, so that no two faces share a plane.
        axle.addOrReplaceChild("hub", CubeListBuilder.create()
            .texOffs(24, 0).addBox(-1.5F, -1.25F, -1.5F, 3, 2.5F, 3), turned(1));
        PartDefinition wheel = mesh.getRoot().addOrReplaceChild(WHEEL, CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < SPOKES; i++) {
            wheel.addOrReplaceChild("spoke_" + i, CubeListBuilder.create()
                .texOffs(12, 0).addBox(-0.5F, -0.5F, 1, 1, 1, 4.5F)
                .texOffs(0, 7).addBox(-RIM_PIECE / 2, -1.15F, RIM_OUTER - 2, RIM_PIECE, 2.3F, 2)
                .texOffs(12, 7).addBox(-0.5F, -0.5F, RIM_OUTER, 1, 1, 0.5F)
                .texOffs(24, 7).addBox(-1, -1, RIM_OUTER + 0.5F, 2, 2, 1.25F)
                .texOffs(36, 7).addBox(-0.5F, -0.5F, RIM_OUTER + 1.75F, 1, 1, 0.75F), turned(i));
            wheel.addOrReplaceChild("rim_" + i, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-RIM_PIECE / 2, -1, RIM_OUTER - 2, RIM_PIECE, 2, 2), turned(i + 0.5F));
        }
        return LayerDefinition.create(mesh, 64, 16);
    }

    private static PartPose turned(float spokes) {
        return PartPose.rotation(0, spokes * WheelSpin.SPOKE * Mth.DEG_TO_RAD, 0);
    }

    public void render(PoseStack pose, VertexConsumer out, float angle, int light, int color) {
        axle.render(pose, out, light, OverlayTexture.NO_OVERLAY, color);
        wheel.yRot = angle * Mth.DEG_TO_RAD;
        wheel.render(pose, out, light, OverlayTexture.NO_OVERLAY, color);
    }
}
