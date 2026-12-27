package io.github.felipebfranco.soberania.bridge.client.tools3d;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.tiers.MetalEffect;
import java.io.IOException;
import java.io.Reader;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws what the powers of the tools leave in the world, with the same meshes and light as the tools. Made again whenever the resources are reloaded. */
public final class EffectRenderer extends EntityRenderer<MetalEffect> {
    private static final float JUDGEMENT_SIZE = 5;
    /** From the hand to the tip of the sword, in blocks. */
    private static final float TIP = 2;
    private final Map<MetalEffect.Kind, ToolMesh> meshes = new EnumMap<>(MetalEffect.Kind.class);

    public EffectRenderer(EntityRendererProvider.Context context) {
        super(context);
        read(context, MetalEffect.Kind.CRYSTALS, "cristais_de_velarita");
        read(context, MetalEffect.Kind.SLASH, "corte_de_soberanio");
        // The sword of the Judgement is the sovereign sword itself, five times as big and made of light.
        read(context, MetalEffect.Kind.JUDGEMENT, "espada_de_soberanio");
    }

    private void read(EntityRendererProvider.Context context, MetalEffect.Kind kind, String name) {
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "armas3d/" + name + ".json");
        try (Reader reader = context.getResourceManager().openAsReader(file)) {
            meshes.put(kind, ToolMesh.of(JsonParser.parseReader(reader).getAsJsonObject()));
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().error("Unreadable effect {}", file, e);
        }
    }

    @Override
    public void render(MetalEffect effect, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        ToolMesh mesh = meshes.get(effect.kind());
        if (mesh == null) return;
        float age = effect.tickCount + partial;
        pose.pushPose();
        switch (effect.kind()) {
            case CRYSTALS -> crystals(effect, age, pose);
            case SLASH -> slash(effect, age, pose);
            case JUDGEMENT -> judgement(effect, age, pose);
        }
        pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
        ToolMesh.Moment moment = new ToolMesh.Moment(true, effect.level().getGameTime(), partial, 0, 0.6F);
        mesh.body(pose.last(), buffers.getBuffer(ToolRenderer.BODY), moment, effect.kind() == MetalEffect.Kind.CRYSTALS ? Math.max(light, LightTexture.pack(10, 0)) : LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        mesh.glow(pose.last(), buffers.getBuffer(ToolRenderer.GLOW), moment);
        pose.popPose();
    }

    /** They shoot out of the ground in a fifth of a second, and sink back at the end. */
    private static void crystals(MetalEffect effect, float age, PoseStack pose) {
        float in = Mth.clamp(age / 4, 0, 1), out = Mth.clamp((effect.life() - age) / 5, 0, 1), grown = (1 - (1 - in) * (1 - in)) * out;
        float size = Mth.clamp(effect.width() / 0.6F, 0.8F, 4);
        pose.translate(0, -1.6F * size * (1 - grown), 0);
        pose.mulPose(Axis.YP.rotationDegrees(-effect.getYRot()));
        pose.scale(size, size, size);
    }

    private static void slash(MetalEffect effect, float age, PoseStack pose) {
        float size = Mth.clamp(0.4F + age * 0.3F, 0, 1) * Mth.clamp((effect.life() - age) / 3, 0, 1);
        pose.mulPose(Axis.YP.rotationDegrees(-effect.getYRot()));
        pose.mulPose(Axis.XP.rotationDegrees(effect.getXRot()));
        // Lying down, the edge ahead, a little aslant as the arm that struck.
        pose.mulPose(Axis.ZP.rotationDegrees(14));
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.ZP.rotationDegrees(90));
        pose.scale(size, size, size);
    }

    /** Falls faster and faster, stays in the ground, and thins out into nothing. */
    private static void judgement(MetalEffect effect, float age, PoseStack pose) {
        float fall = Mth.clamp(age / MetalEffect.FALL, 0, 1), thin = Mth.clamp((effect.life() - age) / 8, 0, 1);
        pose.translate(0, TIP * JUDGEMENT_SIZE - 0.9F + 16 * (1 - fall * fall), 0);
        pose.mulPose(Axis.YP.rotationDegrees(-effect.getYRot()));
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.scale(JUDGEMENT_SIZE * thin, JUDGEMENT_SIZE, JUDGEMENT_SIZE * thin);
    }

    @Override
    public ResourceLocation getTextureLocation(MetalEffect effect) {
        return ToolRenderer.TEXTURE;
    }
}
