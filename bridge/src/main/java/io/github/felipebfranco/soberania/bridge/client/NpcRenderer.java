package io.github.felipebfranco.soberania.bridge.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.npc.NpcTexts;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/** Draws an NPC as a player-shaped person with the skin its file names, or with a real player's. */
public final class NpcRenderer extends HumanoidMobRenderer<SoberaniaNpc, PlayerModel<SoberaniaNpc>> {
    private static final double NAME_DISTANCE_SQR = 12 * 12;
    private static final int SPEECH_WIDTH = 150;
    /** From the top of the head to the bottom of the lines: the name fits in between. */
    private static final float SPEECH_ABOVE = 0.62F;
    private static final float SPEECH_SCALE = 0.02F;
    private static final int SPEECH_COLOR = 0xFFF0DCFF;
    private static final int SPEECH_BACKGROUND = 0xA01A0E26;

    private final PlayerModel<SoberaniaNpc> wide;
    private final PlayerModel<SoberaniaNpc> slim;
    private final EmperorModel emperor;

    public NpcRenderer(EntityRendererProvider.Context context) {
        super(context, new GuardPose(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        wide = model;
        slim = new GuardPose(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        emperor = new EmperorModel(context);
        addLayer(new Glow());
    }

    @Override
    public void render(SoberaniaNpc npc, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        PlayerSkin borrowed = borrowed(npc);
        boolean slimArms = borrowed != null ? borrowed.model() == PlayerSkin.Model.SLIM : npc.skin().contains(SoberaniaNpc.SLIM);
        if (npc.isEnthroned()) {
            emperor.render(npc, getTextureLocation(npc), slimArms, partialTick, pose, buffer, light);
            if (shouldShowName(npc)) renderNameTag(npc, npc.getDisplayName(), pose, buffer, light, partialTick);
            return;
        }
        model = slimArms ? slim : wide;
        super.render(npc, yaw, partialTick, pose, buffer, light);
        if (!npc.saying().isEmpty() && entityRenderDispatcher.distanceToSqr(npc) < NAME_DISTANCE_SQR) speak(npc, pose, buffer);
    }

    /** What it says aloud, in lines above the name. */
    private void speak(SoberaniaNpc npc, PoseStack pose, MultiBufferSource buffer) {
        Font font = getFont();
        List<FormattedCharSequence> lines = font.split(Component.literal(NpcTexts.read(npc.saying())), SPEECH_WIDTH);
        pose.pushPose();
        pose.translate(0, npc.getBbHeight() + SPEECH_ABOVE, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(SPEECH_SCALE, -SPEECH_SCALE, SPEECH_SCALE);
        for (int i = 0; i < lines.size(); i++) {
            FormattedCharSequence line = lines.get(i);
            font.drawInBatch(line, -font.width(line) / 2F, (i - lines.size()) * (font.lineHeight + 1), SPEECH_COLOR, false, pose.last().pose(), buffer,
                Font.DisplayMode.NORMAL, SPEECH_BACKGROUND, LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(SoberaniaNpc npc) {
        PlayerSkin borrowed = borrowed(npc);
        if (borrowed != null) return borrowed.texture();
        return texture(npc, "");
    }

    private static ResourceLocation texture(SoberaniaNpc npc, String ending) {
        String skin = npc.skin();
        int at = skin.indexOf('@');
        String name = (at < 0 ? skin : skin.substring(0, at)).replace(SoberaniaNpc.SLIM, "");
        return ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "textures/entity/npc/" + name + ending + ".png");
    }

    /** The runes and lenses of a skin that has a {@code _brilho} texture shine in the dark. */
    private final class Glow extends RenderLayer<SoberaniaNpc, PlayerModel<SoberaniaNpc>> {
        private final Map<String, Optional<RenderType>> found = new HashMap<>();

        Glow() {
            super(NpcRenderer.this);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffer, int light, SoberaniaNpc npc, float limbSwing, float limbSwingAmount,
                           float partialTick, float age, float headYaw, float headPitch) {
            if (npc.isInvisible() || borrowed(npc) != null) return;
            found.computeIfAbsent(npc.skin(), skin -> {
                ResourceLocation glow = texture(npc, "_brilho");
                return Minecraft.getInstance().getResourceManager().getResource(glow).map(file -> RenderType.eyes(glow));
            }).ifPresent(type -> getParentModel().renderToBuffer(pose, buffer.getBuffer(type), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY));
        }
    }

    /** The player's own skin, once the game has fetched it. Without internet the NPC keeps the one from its file. */
    private static @Nullable PlayerSkin borrowed(SoberaniaNpc npc) {
        int at = npc.skin().indexOf('@');
        if (at < 0) return null;
        GameProfile profile = ready(SkullBlockEntity.fetchGameProfile(npc.skin().substring(at + 1)), Optional.<GameProfile>empty()).orElse(null);
        if (profile == null) return null;
        PlayerSkin skin = ready(Minecraft.getInstance().getSkinManager().getOrLoad(profile), null);
        return skin == null || skin.textureUrl() == null ? null : skin;
    }

    private static <T> T ready(CompletableFuture<T> future, T otherwise) {
        return future.isDone() && !future.isCompletedExceptionally() ? future.join() : otherwise;
    }

    @Override
    protected boolean shouldShowName(SoberaniaNpc npc) {
        return super.shouldShowName(npc) && entityRenderDispatcher.distanceToSqr(npc) < NAME_DISTANCE_SQR;
    }
}
