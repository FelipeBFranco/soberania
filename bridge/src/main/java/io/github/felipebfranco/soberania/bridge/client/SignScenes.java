package io.github.felipebfranco.soberania.bridge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.capital.CapitalSigns;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The capital's floating signs: a plate of dark glass held up by a thread of light, always turned to whoever looks. From afar only the name,
 * grown to stay readable; from nearby, also a line about what is done there. What stands in front hides them, as it would anything else.
 */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID, value = Dist.CLIENT)
public final class SignScenes {
    /** Same colors as the menu and the logo. */
    private static final int GOLD = 0xF2C766, DEEP_GOLD = 0xD9A441, LILAC = 0xD9A6FF, PURPLE = 0x9B5CF0, PARCHMENT = 0xE8DCC0;
    private static final int GLASS_TOP = 0x2A1548, GLASS_BOTTOM = 0x0E0A1C;
    private static final float LINE_SIZE = 0.72F;
    private static final int PADDING = 7;
    /** Walking through one, it fades out instead of filling the screen. */
    private static final float GONE_AT = 1, WHOLE_AT = 2.5F;

    /**
     * How each kind behaves, in blocks: size of one dot of the letters, distance up to which the size is real, how many times it may grow
     * beyond that, from how far the name is seen and from how far the line under it.
     */
    enum Kind {
        LANDMARK(0.045F, 14, 3.6F, 130, 70),
        BUILDING(0.032F, 10, 2.8F, 60, 24),
        WING(0.032F, 10, 2, 40, 18),
        STALL(0.021F, 7, 1.7F, 22, 8),
        INSIDE(0.024F, 8, 1.7F, 24, 11);

        final float dot, near, growth, reach, lineReach;

        Kind(float dot, float near, float growth, float reach, float lineReach) {
            this.dot = dot;
            this.near = near;
            this.growth = growth;
            this.reach = reach;
            this.lineReach = lineReach;
        }

        static Kind of(String tipo) {
            return switch (tipo) {
                case "marco" -> LANDMARK;
                case "predio" -> BUILDING;
                case "ala" -> WING;
                case "banca" -> STALL;
                default -> INSIDE;
            };
        }

        /** Size of a dot for eyes this far away. */
        float dot(float distance) {
            return dot * Mth.clamp(distance / near, 1, growth);
        }

        /** From 0, unseen, to 1. */
        float strength(float distance, float reach) {
            float far = Mth.clamp((reach - distance) / (reach * 0.15F), 0, 1);
            return far * Mth.clamp((distance - GONE_AT) / (WHOLE_AT - GONE_AT), 0, 1);
        }
    }

    private record Seen(CapitalSigns.Sign sign, Kind kind, Vec3 from, float distance) {}

    private static @Nullable BlockPos site;

    private SignScenes() {}

    public static void setSite(@Nullable BlockPos origin) {
        site = origin;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        site = null;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (site == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || !BridgeConfig.SIGNS.get()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.level.dimension() != Level.OVERWORLD || !Minecraft.renderNames() && !BridgeConfig.SIGNS_IN_PHOTOS.get()) return;
        List<Seen> seen = look(event);
        if (seen.isEmpty()) return;
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        float time = (minecraft.level.getGameTime() % 24000 + event.getPartialTick().getGameTimeDeltaPartialTick(false)) / 20;
        for (Seen each : seen) draw(each, minecraft.font, buffers, time);
    }

    /** The ones in sight, the farthest first: they are see-through. */
    private static List<Seen> look(RenderLevelStageEvent event) {
        Vec3 camera = event.getCamera().getPosition();
        float farther = BridgeConfig.SIGNS_REACH.get().floatValue();
        List<Seen> seen = new ArrayList<>();
        for (CapitalSigns.Sign sign : CapitalSigns.all()) {
            Vec3 at = new Vec3(site.getX() + sign.x(), site.getY() + sign.y(), site.getZ() + sign.z());
            Kind kind = Kind.of(sign.tipo());
            double reach = kind.reach * farther;
            if (at.distanceToSqr(camera) > reach * reach || !event.getFrustum().isVisible(AABB.ofSize(at, 12, 6, 12))) continue;
            Vec3 from = at.subtract(camera);
            seen.add(new Seen(sign, kind, from, (float) from.length()));
        }
        seen.sort(Comparator.comparingDouble(Seen::distance).reversed());
        return seen;
    }

    private static void draw(Seen seen, Font font, MultiBufferSource.BufferSource buffers, float time) {
        Kind kind = seen.kind;
        float strength = kind.strength(seen.distance, kind.reach * BridgeConfig.SIGNS_REACH.get().floatValue());
        if (strength < 0.05F) return;
        boolean gold = !seen.sign.cor().equals("mana");
        Component title = Component.translatable(seen.sign.title()).withStyle(ChatFormatting.BOLD);
        Component line = Component.translatable(seen.sign.line());
        float unfolded = Mth.clamp((kind.lineReach - seen.distance) / (kind.lineReach * 0.2F), 0, 1);
        float titleWidth = font.width(title), lineWidth = font.width(line) * LINE_SIZE;
        float half = Mth.lerp(unfolded, titleWidth, Math.max(titleWidth, lineWidth)) / 2 + PADDING;
        float top = -PADDING + 1, bottom = 8 + PADDING - 1 + 9 * unfolded;

        // Drawn a little closer than it is, and that much smaller: it looks the same, and does not sink into the wall behind it.
        float dot = kind.dot(seen.distance) * BridgeConfig.SIGNS_SIZE.get().floatValue();
        float closer = Math.min(half * dot, seen.distance * 0.35F) / seen.distance;
        dot *= 1 - closer;
        Vec3 at = seen.from.scale(1 - closer);

        PoseStack pose = new PoseStack();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(-at.x, -at.z)));
        pose.scale(dot, -dot, dot);
        pose.translate(0, -(top + bottom) / 2, 0);
        Matrix4f matrix = pose.last().pose();

        plate(new Pen(buffers.getBuffer(BarrierLight.TYPE), matrix, strength), half, top, bottom, gold, time + seen.sign.id().hashCode() % 97);
        buffers.endBatch(BarrierLight.TYPE);
        pose.translate(0, 0, 0.05F / dot * 0.1F);
        matrix = pose.last().pose();
        write(font, title, -titleWidth / 2 + 0.5F, 0, gold ? GOLD : LILAC, strength, matrix, buffers);
        if (unfolded * strength > 0.05F) {
            pose.translate(-lineWidth / 2, 11, 0);
            pose.scale(LINE_SIZE, LINE_SIZE, LINE_SIZE);
            write(font, line, 0, 0, PARCHMENT, unfolded * strength, pose.last().pose(), buffers);
        }
        buffers.endBatch();
    }

    private static void write(Font font, Component text, float x, float y, int color, float strength, Matrix4f matrix, MultiBufferSource buffers) {
        font.drawInBatch(text, x, y, FastColor.ARGB32.color((int) (strength * 255), color), false, matrix, buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
    }

    private static void plate(Pen pen, float half, float top, float bottom, boolean gold, float time) {
        int edge = gold ? DEEP_GOLD : PURPLE, corner = gold ? PURPLE : DEEP_GOLD;
        float breath = 0.5F + 0.5F * Mth.sin(time * 1.6F);
        // The glow around it, and the thread of light that holds it.
        float glow = 0.22F + 0.1F * breath;
        pen.fade(-half, top - 4, half, top, PURPLE, 0, glow);
        pen.fade(-half, bottom, half, bottom + 4, PURPLE, glow, 0);
        pen.fade(-0.5F, bottom + 1, 0.5F, bottom + 22, edge, 0.85F, 0);
        pen.fade(-2, bottom + 1, 2, bottom + 14, PURPLE, 0.3F, 0);
        // Dark glass, with a bar of light going down it now and then.
        pen.blend(-half, top, half, bottom, GLASS_TOP, 0.82F, GLASS_BOTTOM, 0.7F);
        float bar = Mth.lerp(time * 0.22F % 1 * 2.2F, top, bottom);
        if (bar < bottom - 2) pen.blend(-half, bar, half, bar + 2, LILAC, 0, LILAC, 0.16F);
        // The frame: a fine line, and brighter corners.
        pen.box(-half, top, half, top + 0.7F, edge, 0.9F);
        pen.box(-half, bottom - 0.7F, half, bottom, edge, 0.9F);
        pen.box(-half, top, -half + 0.7F, bottom, edge, 0.45F);
        pen.box(half - 0.7F, top, half, bottom, edge, 0.45F);
        for (int side = -1; side <= 1; side += 2) {
            float x = side * half;
            pen.box(Math.min(x + side, x - side * 5), top - 1, Math.max(x + side, x - side * 5), top + 0.5F, corner, 1);
            pen.box(Math.min(x + side, x - side * 5), bottom - 0.5F, Math.max(x + side, x - side * 5), bottom + 1, corner, 1);
            pen.box(Math.min(x + side, x - side * 0.5F), top - 1, Math.max(x + side, x - side * 0.5F), top + 4, corner, 1);
            pen.box(Math.min(x + side, x - side * 0.5F), bottom - 4, Math.max(x + side, x - side * 0.5F), bottom + 1, corner, 1);
        }
        // The crystal on top.
        pen.diamond(0, top - 0.5F, 4.2F, PURPLE, 0.35F + 0.35F * breath);
        pen.diamond(0, top - 0.5F, 2.8F, gold ? GOLD : LILAC, 1);
        pen.diamond(0, top - 0.5F, 1.3F, 0xFFFFFF, 0.5F + 0.5F * breath);
    }

    /** Flat shapes on the plate, in dots of the letters, y going down. */
    private record Pen(VertexConsumer light, Matrix4f matrix, float strength) {
        void box(float x0, float y0, float x1, float y1, int color, float alpha) {
            blend(x0, y0, x1, y1, color, alpha, color, alpha);
        }

        void fade(float x0, float y0, float x1, float y1, int color, float alphaTop, float alphaBottom) {
            blend(x0, y0, x1, y1, color, alphaTop, color, alphaBottom);
        }

        void blend(float x0, float y0, float x1, float y1, int colorTop, float alphaTop, int colorBottom, float alphaBottom) {
            dot(x0, y0, colorTop, alphaTop);
            dot(x0, y1, colorBottom, alphaBottom);
            dot(x1, y1, colorBottom, alphaBottom);
            dot(x1, y0, colorTop, alphaTop);
        }

        void diamond(float x, float y, float size, int color, float alpha) {
            dot(x, y - size, color, alpha);
            dot(x - size, y, color, alpha);
            dot(x, y + size, color, alpha);
            dot(x + size, y, color, alpha);
        }

        private void dot(float x, float y, int color, float alpha) {
            light.addVertex(matrix, x, y, 0).setColor(FastColor.ARGB32.color((int) (Mth.clamp(alpha * strength, 0, 1) * 255), color));
        }
    }
}
