package io.github.felipebfranco.soberania.bridge.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.jetbrains.annotations.Nullable;

/** The wheels that are turning right now: how they move, shine and sound. A wheel at rest has nothing here. */
public final class DharmaWheels {
    static final ModelLayerLocation MODEL =
        new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "roda_do_dharma"), "main");

    private static final ResourceLocation TEXTURE = texture("roda_do_dharma");
    private static final ResourceLocation FLASH = texture("clarao_da_roda");
    private static final SoundEvent TURN_SOUND = sound("gira");
    /** Louder than 1 only means heard from farther. */
    private static final SoundEvent COMPLETE_SOUND = sound("completa");
    /** Half the side of the flash, in blocks: it closes in while the wheel turns, and spreads again as it dies out. */
    private static final float FLASH_FROM = 0.7F;
    private static final float FLASH_TO = 1;
    private static final float STRONG_FLASH_TO = 2.1F;
    private static final float FLASH_STRENGTH = 0.55F;

    /** On the player's own screen, in first person. */
    private static final float HUD_SCALE = 26;
    private static final int HUD_BOTTOM = 96;
    private static final float HUD_TILT = 52;

    private static final Int2ObjectMap<WheelSpin> SPINS = new Int2ObjectOpenHashMap<>();
    /** Only runs while a wheel turns. */
    private static int clock;
    @Nullable
    private static DharmaWheelModel hudWheel;

    private DharmaWheels() {}

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "textures/entity/" + name + ".png");
    }

    private static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "roda." + name));
    }

    static void setHudWheel(DharmaWheelModel wheel) {
        hudWheel = wheel;
    }

    public static void turn(int playerId, boolean strong) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return;
        if (!(minecraft.level.getEntity(playerId) instanceof Player player)) return;
        // Must not give away someone who is invisible.
        if (player != minecraft.player && player.isInvisible()) return;

        WheelSpin spin = SPINS.get(playerId);
        // Hits on every tick would keep it from ever reaching the next spoke.
        if (spin != null && spin.isTurning(clock) && !strong) return;
        if (spin == null) SPINS.put(playerId, new WheelSpin(clock, strong));
        else spin.again(clock, strong);

        play(player, TURN_SOUND, 0.8F, 0);
        if (strong) play(player, COMPLETE_SOUND, 2, WheelSpin.STRONG_TURN);
    }

    private static void play(Player player, SoundEvent sound, float volume, int delay) {
        SimpleSoundInstance instance = new SimpleSoundInstance(sound, SoundSource.PLAYERS, volume, 1, player.getRandom(),
            player.getX(), player.getEyeY(), player.getZ());
        if (delay == 0) Minecraft.getInstance().getSoundManager().play(instance);
        else Minecraft.getInstance().getSoundManager().playDelayed(instance, delay);
    }

    static void tick() {
        if (SPINS.isEmpty() || Minecraft.getInstance().isPaused()) return;
        clock++;
        SPINS.values().removeIf(spin -> spin.isOver(clock));
    }

    static void clear() {
        SPINS.clear();
    }

    /** The wheel around the origin of the pose, with its turn and glow if the player has just adapted. */
    static void draw(DharmaWheelModel wheel, PoseStack pose, MultiBufferSource buffers, int playerId, float partialTick, int light, int color) {
        WheelSpin spin = SPINS.get(playerId);
        float now = clock + partialTick;
        float angle = spin == null ? 0 : spin.angle(now);
        wheel.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), angle, light, color);
        float glow = spin == null ? 0 : spin.glow(now);
        // The same wheel again, added on top of itself.
        if (glow > 0) wheel.render(pose, buffers.getBuffer(RenderType.eyes(TEXTURE)), angle, LightTexture.FULL_BRIGHT, gold(glow));
    }

    /** The flash around the wheel, which always faces the camera. The pose is at the player's feet and not turned. */
    static void drawFlash(RenderPlayerEvent.Post event) {
        if (SPINS.isEmpty()) return;
        Player player = event.getEntity();
        WheelSpin spin = SPINS.get(player.getId());
        if (spin == null || player.isInvisible()) return;

        float glow = spin.glow(clock + event.getPartialTick());
        float size = FLASH_FROM + ((spin.isStrong() ? STRONG_FLASH_TO : FLASH_TO) - FLASH_FROM) * (1 - glow);
        int color = grey(glow * (spin.isStrong() ? 1 : FLASH_STRENGTH));
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, player.getBbHeight() + 0.4F * player.getScale(), 0);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.scale(size, size, size);
        VertexConsumer out = event.getMultiBufferSource().getBuffer(RenderType.eyes(FLASH));
        // This render type hides back faces, so there is one for each side.
        for (int side = -1; side <= 1; side += 2) {
            corner(out, pose, -side, -1, color);
            corner(out, pose, side, -1, color);
            corner(out, pose, side, 1, color);
            corner(out, pose, -side, 1, color);
        }
        pose.popPose();
    }

    private static void corner(VertexConsumer out, PoseStack pose, int x, int y, int color) {
        out.addVertex(pose.last(), x, y, 0)
            .setColor(color)
            .setUv((x + 1) / 2F, (y + 1) / 2F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT)
            .setNormal(0, 1, 0);
    }

    /** Added light is as strong as its color. Less green and blue, or the gold would turn into lemon. */
    static int gold(float strength) {
        return FastColor.ARGB32.colorFromFloat(1, strength, 0.7F * strength, 0.3F * strength);
    }

    /** For the flash, which has its color in the texture. */
    private static int grey(float strength) {
        return FastColor.ARGB32.colorFromFloat(1, strength, strength, strength);
    }

    /** In first person nobody sees their own wheel: a small one shows over the hotbar while it turns. */
    static void drawHud(GuiGraphics graphics, DeltaTracker delta) {
        if (SPINS.isEmpty() || hudWheel == null) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !minecraft.options.getCameraType().isFirstPerson()) return;
        WheelSpin spin = SPINS.get(minecraft.player.getId());
        if (spin == null) return;

        float partialTick = delta.getGameTimeDeltaPartialTick(false);
        // Grows in with the glow and shrinks away with it.
        float scale = HUD_SCALE * (float) Math.sqrt(spin.glow(clock + partialTick));
        if (scale < 1) return;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(graphics.guiWidth() / 2F, graphics.guiHeight() - HUD_BOTTOM, 50);
        pose.scale(scale, scale, -scale);
        pose.mulPose(Axis.XP.rotationDegrees(HUD_TILT));
        Lighting.setupForEntityInInventory();
        draw(hudWheel, pose, graphics.bufferSource(), minecraft.player.getId(), partialTick, LightTexture.FULL_BRIGHT, -1);
        graphics.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
    }
}
