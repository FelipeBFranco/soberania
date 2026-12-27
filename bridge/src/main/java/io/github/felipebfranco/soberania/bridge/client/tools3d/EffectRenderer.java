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
    private final Map<MetalEffect.Kind, ToolMesh> meshes = new EnumMap<>(MetalEffect.Kind.class);

    public EffectRenderer(EntityRendererProvider.Context context) {
        super(context);
        read(context, MetalEffect.Kind.CRYSTALS, "cristais_de_velarita");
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
        }
        pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
        ToolMesh.Moment moment = new ToolMesh.Moment(true, effect.level().getGameTime(), partial, 0, 0.6F);
        mesh.body(pose.last(), buffers.getBuffer(ToolRenderer.BODY), moment, Math.max(light, LightTexture.pack(10, 0)), OverlayTexture.NO_OVERLAY);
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

    @Override
    public ResourceLocation getTextureLocation(MetalEffect effect) {
        return ToolRenderer.TEXTURE;
    }
}
