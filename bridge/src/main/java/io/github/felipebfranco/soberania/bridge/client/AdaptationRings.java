package io.github.felipebfranco.soberania.bridge.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** The gear of iron and golden runes behind the head of whoever has just adapted (skill Adaptability). */
public final class AdaptationRings {
    /** Three square cells side by side: gear, runes and glow. Drawn by {@code arte/gerar_anel.py}. */
    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "textures/effect/anel_da_adaptacao.png");
    private static final int CELLS = 3;
    private static final int GEAR = 0;
    private static final int RUNES = 1;
    private static final int GLOW = 2;

    /** In blocks. */
    private static final float RADIUS = 0.75F;
    private static final float ABOVE_HEAD = 0.1F;
    private static final float BEHIND_HEAD = 0.4F;
    /** The gear is a few copies one behind the other, which gives it thickness. */
    private static final int GEAR_SLICES = 4;
    private static final float SLICE = 0.02F;

    /** On the player's own screen, in first person. */
    private static final int HUD_SIZE = 32;
    private static final int HUD_BOTTOM = 84;
    private static final float HUD_ALPHA = 0.6F;

    private static final Int2ObjectMap<AdaptationRing> RINGS = new Int2ObjectOpenHashMap<>();
    private static int clock;

    private AdaptationRings() {}

    public static void turn(int playerId, boolean immune) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return;
        if (!(minecraft.level.getEntity(playerId) instanceof Player player)) return;
        // Must not give away someone who is invisible.
        if (player != minecraft.player && player.isInvisibleTo(minecraft.player)) return;

        AdaptationRing ring = RINGS.get(playerId);
        int soundDelay = 0;
        if (ring == null || ring.isOver(clock)) {
            RINGS.put(playerId, new AdaptationRing(clock, immune));
            soundDelay = AdaptationRing.WINDUP;
        } else {
            ring.turnAgain(clock, immune);
        }
        play(player, SoundEvents.CHAIN_PLACE, 0.7F, 0.6F, soundDelay);
        if (immune) {
            play(player, SoundEvents.ANVIL_LAND, 0.35F, 1.4F, soundDelay);
            play(player, SoundEvents.BELL_BLOCK, 1, 0.7F, soundDelay);
        } else {
            play(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.5F, 0.8F, soundDelay);
        }
    }

    private static void play(Player player, SoundEvent sound, float volume, float pitch, int delay) {
        SimpleSoundInstance instance = new SimpleSoundInstance(sound, SoundSource.PLAYERS, volume, pitch, player.getRandom(),
            player.getX(), player.getEyeY(), player.getZ());
        if (delay == 0) Minecraft.getInstance().getSoundManager().play(instance);
        else Minecraft.getInstance().getSoundManager().playDelayed(instance, delay);
    }

    static void tick() {
        if (RINGS.isEmpty() || Minecraft.getInstance().isPaused()) return;
        clock++;
        RINGS.values().removeIf(ring -> ring.isOver(clock));
    }

    static void clear() {
        RINGS.clear();
    }

    /** The pose is at the player's feet and not turned. */
    static void draw(RenderPlayerEvent.Post event) {
        if (RINGS.isEmpty()) return;
        Player player = event.getEntity();
        AdaptationRing ring = RINGS.get(player.getId());
        if (ring == null) return;

        float partialTick = event.getPartialTick();
        float now = clock + partialTick;
        float scale = player.getScale();
        PoseStack pose = event.getPoseStack();
        VertexConsumer out = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        pose.pushPose();
        pose.translate(0, player.getBbHeight() + ABOVE_HEAD * scale, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partialTick, player.yHeadRotO, player.yHeadRot)));
        pose.translate(0, 0, BEHIND_HEAD * scale);
        float size = RADIUS * scale * ring.size(now);
        pose.scale(size, size, scale);

        float alpha = ring.alpha(now);
        float angle = ring.angle(now);
        if (ring.isImmune()) {
            float glow = ring.glow(now);
            disc(out, pose, GLOW, GEAR_SLICES * SLICE, 0, 1 + 0.8F * glow, 1, alpha * (1 - glow));
        }
        for (int slice = GEAR_SLICES - 1; slice >= 0; slice--) {
            boolean face = slice == 0 || slice == GEAR_SLICES - 1;
            disc(out, pose, GEAR, slice * SLICE, angle, 1, face ? 1 : 0.55F, alpha);
        }
        disc(out, pose, RUNES, GEAR_SLICES * SLICE / 2, -angle, 1, 1, alpha);
        pose.popPose();
    }

    /** One cell of the texture as a square from -1 to 1, turned around its center. */
    private static void disc(VertexConsumer out, PoseStack pose, int cell, float z, float angle, float size, float shade, float alpha) {
        int color = FastColor.ARGB32.colorFromFloat(alpha, shade, shade, shade);
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(angle));
        corner(out, pose, cell, -size, -size, z, color);
        corner(out, pose, cell, size, -size, z, color);
        corner(out, pose, cell, size, size, z, color);
        corner(out, pose, cell, -size, size, z, color);
        pose.popPose();
    }

    private static void corner(VertexConsumer out, PoseStack pose, int cell, float x, float y, float z, int color) {
        out.addVertex(pose.last(), x, y, z)
            .setColor(color)
            .setUv((cell + (x > 0 ? 1 : 0)) / (float) CELLS, y > 0 ? 0 : 1)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT)
            // Straight up is lit in full from every side.
            .setNormal(0, 1, 0);
    }

    /** In first person nobody sees their own head: a small ring shows over the hotbar instead. */
    static void drawHud(GuiGraphics graphics, DeltaTracker delta) {
        if (RINGS.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !minecraft.options.getCameraType().isFirstPerson()) return;
        AdaptationRing ring = RINGS.get(minecraft.player.getId());
        if (ring == null) return;

        float now = clock + delta.getGameTimeDeltaPartialTick(false);
        float angle = ring.angle(now);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(graphics.guiWidth() / 2F, graphics.guiHeight() - HUD_BOTTOM - HUD_SIZE / 2F, 0);
        pose.scale(ring.size(now), ring.size(now), 1);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, ring.alpha(now) * HUD_ALPHA);
        hudDisc(graphics, GEAR, angle);
        hudDisc(graphics, RUNES, -angle);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        pose.popPose();
    }

    private static void hudDisc(GuiGraphics graphics, int cell, float angle) {
        graphics.pose().pushPose();
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        graphics.blit(TEXTURE, -HUD_SIZE / 2, -HUD_SIZE / 2, cell * HUD_SIZE, 0, HUD_SIZE, HUD_SIZE, CELLS * HUD_SIZE, HUD_SIZE);
        graphics.pose().popPose();
    }
}
