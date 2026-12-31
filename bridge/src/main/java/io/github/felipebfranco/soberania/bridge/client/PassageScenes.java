package io.github.felipebfranco.soberania.bridge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.capital.passage.PassageRules;
import io.github.felipebfranco.soberania.bridge.network.PassagePayload;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * What the passage to the capital looks like: a circle of runes on the ground, another with a crown over the head, that counts the time in
 * gold. At the end the body comes apart from the feet up, as whatever meets the barrier does, and on the plaza it is put back together.
 */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID, value = Dist.CLIENT)
public final class PassageScenes {
    private static final int PURPLE = 0x9B3DFF, LILAC = 0xD9A6FF, GOLD = 0xFFC94F, RED = 0xFF4A5E;
    /** Made by arte/gerar_circulo.py: four pieces in shades of gray. */
    private static final ResourceLocation CIRCLE = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "textures/entity/circulo_do_imperio.png");
    private static final RenderType PAINT = PassageLight.painted(CIRCLE), SHINE = PassageLight.added(CIRCLE), BODY = PassageLight.painted(BarrierScenes.ENERGY);
    private static final int RUNES = 0, STAR = 1, CROWN = 2, BAND = 3;
    /** Where the band is in its piece, from the middle to the edge. */
    private static final float BAND_FROM = 0.80F, BAND_TO = 1;
    private static final int BAND_SIDES = 60;
    private static final int OPENS = 16, CLOSES = 14, SHATTERS = 12, STAYS = 12;
    /** If the server never says how it ended. */
    private static final int LET_GO = 60;
    private static final double SEEN_FROM = 72;
    /** For whoever sees it from inside, the screen is covered only at the very end, and is soon clear. */
    private static final int VEIL_IN = 16, VEIL_OUT = 14;

    private enum Phase {CALLING, DISSOLVING, REBUILDING, BROKEN, LEFT}

    private static final class Scene {
        final int who, lasts;
        final ResourceKey<Level> world;
        Phase phase;
        int age, spin;
        /** The feet, now and a tick ago. */
        Vec3 at, before;
        float width = 0.6F, height = 1.8F;
        @Nullable Entity body;
        DissolvingBuffers.Size size = new DissolvingBuffers.Size(1.8F, 0.3F);
        float goneThen;
        /** Its mod did not like to be drawn twice. */
        boolean plain;

        Scene(int who, int lasts, ResourceKey<Level> world, Phase phase, Vec3 at) {
            this.who = who;
            this.lasts = lasts;
            this.world = world;
            this.phase = phase;
            this.at = before = at;
        }

        void turn(Phase next, int age) {
            goneThen = missing(0);
            phase = next;
            this.age = age;
        }

        boolean hasBody() {
            return phase != Phase.LEFT;
        }

        /** How much of the body is not there, from 0 to 1. */
        float missing(float partialTick) {
            return switch (phase) {
                case DISSOLVING -> PassageRules.gone(age + partialTick);
                case REBUILDING -> 1 - PassageRules.back(age + partialTick);
                case BROKEN -> PassageRules.givenBack(goneThen, age + partialTick);
                default -> 0;
            };
        }

        /** Where on the body the edge is, from the feet. */
        float cut(float partialTick) {
            float missing = missing(partialTick);
            return Mth.lerp(phase == Phase.REBUILDING ? 1 - missing : missing, size.bottom, size.top + 0.05F);
        }

        float top() {
            return Math.max(size.top, height);
        }

        Vec3 feet(float partialTick) {
            return before.lerp(at, partialTick);
        }

        float ground() {
            return Mth.clamp(width * 2.6F, 1.5F, 6);
        }

        boolean isOver() {
            return switch (phase) {
                case CALLING -> age > lasts + LET_GO;
                case DISSOLVING -> age > PassageRules.DISSOLVES + LET_GO;
                case REBUILDING -> age > PassageRules.REBUILDS + STAYS + CLOSES;
                case BROKEN -> age > SHATTERS;
                case LEFT -> age > CLOSES;
            };
        }
    }

    private static final List<Scene> SCENES = new ArrayList<>();
    /** Drawing the light over the body, and not the body. */
    private static boolean glowing;

    private PassageScenes() {}

    // What the server says.

    public static void play(PassagePayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        Scene scene = of(payload.who());
        switch (payload.stage()) {
            case OPENS, DISSOLVES -> {
                if (scene == null || scene.phase != Phase.CALLING) {
                    if (scene != null) SCENES.remove(scene);
                    scene = new Scene(payload.who(), payload.lasts(), level.dimension(), Phase.CALLING, payload.spot());
                    scene.age = scene.spin = payload.age();
                    SCENES.add(scene);
                }
                if (payload.stage() == PassagePayload.Stage.DISSOLVES) scene.turn(Phase.DISSOLVING, payload.age());
            }
            case ARRIVES -> {
                Scene other = new Scene(payload.who(), payload.lasts(), Level.OVERWORLD, Phase.REBUILDING, payload.spot());
                if (scene != null) {
                    other.size = scene.size;
                    other.width = scene.width;
                    other.height = scene.height;
                    other.spin = scene.spin;
                    scene.turn(Phase.LEFT, 0);
                }
                // Not whole for a single frame.
                if (level.dimension() == other.world) other.body = level.getEntity(payload.who());
                SCENES.add(other);
            }
            case BREAKS -> {
                if (scene != null && scene.phase != Phase.REBUILDING) scene.turn(Phase.BROKEN, 0);
            }
        }
    }

    @Nullable
    private static Scene of(int who) {
        for (Scene scene : SCENES) if (scene.who == who && scene.hasBody()) return scene;
        return null;
    }

    @Nullable
    private static Scene of(Entity entity) {
        for (Scene scene : SCENES) {
            if (!scene.hasBody()) continue;
            // Just come into sight. The figures drawn on screens may have the number of somebody else.
            if (scene.body == null && scene.who == entity.getId() && scene.world == entity.level().dimension() && entity.level().getEntity(scene.who) == entity) scene.body = entity;
            if (scene.body == entity) return scene;
        }
        return null;
    }

    // As time goes by.

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        SCENES.clear();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (SCENES.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.isPaused()) return;
        for (Scene scene : SCENES) {
            // Coming from another world, it only starts once there is something to see.
            if (scene.phase == Phase.REBUILDING && (scene.world != level.dimension() || minecraft.screen instanceof ReceivingLevelScreen)) continue;
            scene.age++;
            scene.spin++;
            scene.before = scene.at;
            scene.body = scene.world == level.dimension() && scene.hasBody() ? level.getEntity(scene.who) : null;
            if (scene.body != null) {
                scene.width = scene.body.getBbWidth();
                scene.height = scene.body.getBbHeight();
                Vec3 now = scene.body.position();
                // The one who arrives may still be shown on the way here for a moment.
                if (scene.phase != Phase.REBUILDING || now.distanceToSqr(scene.at) < 64) scene.at = now;
            }
            if (scene.world == level.dimension() && minecraft.gameRenderer.getMainCamera().getPosition().distanceToSqr(scene.at) < SEEN_FROM * SEEN_FROM) scatter(level, scene);
        }
        SCENES.removeIf(Scene::isOver);
    }

    private static void scatter(ClientLevel level, Scene scene) {
        RandomSource random = level.random;
        Vec3 at = scene.at;
        float top = scene.top() + 0.4F, wide = Math.max(scene.width, scene.size.reach);
        switch (scene.phase) {
            case CALLING -> {
                // Three threads of dust climb around the body, faster and faster.
                float part = Mth.clamp(scene.age / (float) scene.lasts, 0, 1), pace = 40 - 22 * part;
                for (int i = 0; i < 3; i++) {
                    float climb = (scene.spin / pace + i / 3F) % 1;
                    double angle = scene.spin * (0.12 + 0.1 * part) + i * Math.PI * 2 / 3, far = scene.ground() * (0.9 - 0.4 * climb);
                    level.addParticle(random.nextInt(3) == 0 ? BarrierScenes.SPARK : BarrierScenes.DUST, at.x + Math.cos(angle) * far, at.y + 0.1 + climb * top, at.z + Math.sin(angle) * far, 0, 0.2, 0);
                }
            }
            case DISSOLVING -> {
                if (scene.missing(0) >= 1) return;
                for (int i = 0; i < 9; i++) edge(level, scene, random, wide, 0.8 + random.nextFloat());
            }
            case REBUILDING -> {
                if (scene.missing(0) <= 0) return;
                for (int i = 0; i < 6; i++) edge(level, scene, random, wide, 0.1);
                // What fell apart there comes down here.
                float cut = scene.cut(0);
                for (int i = 0; i < 4; i++)
                    level.addParticle(BarrierScenes.SPARK, at.x + side(random, wide * 1.4), at.y + Mth.lerp(random.nextFloat(), cut, top + 0.3F), at.z + side(random, wide * 1.4), 0, -1.2, 0);
            }
            case BROKEN -> {
                if (scene.age == 1) for (int i = 0; i < 30; i++) {
                    double angle = random.nextFloat() * Math.PI * 2, far = scene.ground() * random.nextFloat();
                    level.addParticle(BarrierScenes.SPARK, at.x + Math.cos(angle) * far, at.y + (random.nextBoolean() ? 0.1 : top), at.z + Math.sin(angle) * far, Math.cos(angle) * 2, 0.4, Math.sin(angle) * 2);
                }
            }
            case LEFT -> {
                if (scene.age < 5) for (int i = 0; i < 8; i++)
                    level.addParticle(BarrierScenes.DUST, at.x + side(random, 0.8), at.y + top * random.nextFloat(), at.z + side(random, 0.8), 0, 2, 0);
            }
        }
    }

    private static void edge(ClientLevel level, Scene scene, RandomSource random, float wide, double up) {
        level.addParticle(random.nextInt(3) == 0 ? BarrierScenes.SPARK : BarrierScenes.DUST, scene.at.x + side(random, wide), scene.at.y + scene.cut(0) + random.nextFloat() * 0.2,
            scene.at.z + side(random, wide), side(random, 1), up, side(random, 1));
    }

    private static double side(RandomSource random, double width) {
        return (random.nextFloat() - 0.5) * width;
    }

    // The body.

    public static boolean isDissolving(Entity entity) {
        if (SCENES.isEmpty()) return false;
        Scene scene = of(entity);
        return scene != null && scene.missing(0) > 0;
    }

    /** From the entity dispatcher: what a body is to be drawn on. */
    public static MultiBufferSource dissolving(Entity entity, MultiBufferSource buffers, PoseStack pose, double x, double y, double z, float partialTick) {
        if (SCENES.isEmpty()) return buffers;
        Scene scene = of(entity);
        // The portrait of the inventory is drawn as big as the screen wants, and stays whole.
        if (scene == null || Math.abs(pose.last().pose().transformDirection(0, 1, 0, new Vector3f()).length() - 1) > 0.01F) return buffers;
        float missing = scene.missing(partialTick), age = scene.age + partialTick;
        boolean rebuilding = scene.phase == Phase.REBUILDING;
        if (missing >= 1) return BarrierScenes.NOTHING;
        float tint = switch (scene.phase) {
            case DISSOLVING -> Mth.clamp(age / 4, 0, 1);
            case REBUILDING -> 1 - Mth.clamp((age - PassageRules.REBUILDS + 6) / 10, 0, 1);
            case BROKEN -> scene.goneThen > 0 ? 1 - Mth.clamp(age / PassageRules.GIVES_BACK, 0, 1) : 0;
            default -> 0;
        };
        if (tint <= 0 && missing <= 0) return glowing ? BarrierScenes.NOTHING : new DissolvingBuffers(buffers, pose.last(), x, y, z, -1000, 0, 0.1F, null, scene.size);
        float rim = Mth.clamp((scene.size.top - scene.size.bottom) * 0.07F, 0.08F, 0.9F);
        float cut = missing > 0 ? scene.cut(partialTick) : rebuilding ? 1000 : -1000;
        return new DissolvingBuffers(buffers, pose.last(), x, y, z, cut, rebuilding, tint, rim, glowing ? BODY : null, true, null);
    }

    // The circles.

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (SCENES.isEmpty() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Camera camera = event.getCamera();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        for (Scene scene : SCENES) {
            if (scene.world != minecraft.level.dimension()) continue;
            Vec3 feet = scene.body != null && scene.phase != Phase.REBUILDING ? scene.body.getPosition(partialTick) : scene.feet(partialTick);
            if (feet.distanceToSqr(camera.getPosition()) > SEEN_FROM * SEEN_FROM) continue;
            drawGlow(minecraft, scene, camera, partialTick, buffers);
            // Twice: once to be seen by day, over a white floor, and once more added on top, to shine.
            drawCircles(scene, feet.subtract(camera.getPosition()), partialTick, buffers.getBuffer(PAINT), 1);
            buffers.endBatch(PAINT);
            drawCircles(scene, feet.subtract(camera.getPosition()), partialTick, buffers.getBuffer(SHINE), 0.45F);
            buffers.endBatch(SHINE);
        }
    }

    private static void drawGlow(Minecraft minecraft, Scene scene, Camera camera, float partialTick, MultiBufferSource.BufferSource buffers) {
        Entity body = scene.body;
        if (body == null || scene.plain || body.isRemoved() || scene.phase == Phase.CALLING || scene.missing(partialTick) >= 1 || body == camera.getEntity() && !camera.isDetached()) return;
        Vec3 at = body.getPosition(partialTick).subtract(camera.getPosition());
        // The body itself may still be waiting to be drawn, and would cover the light.
        buffers.endBatch();
        glowing = true;
        try {
            minecraft.getEntityRenderDispatcher().render(body, at.x, at.y, at.z, Mth.lerp(partialTick, body.yRotO, body.getYRot()), partialTick, new PoseStack(), buffers, LightTexture.FULL_BRIGHT);
        } catch (RuntimeException e) {
            scene.plain = true;
            SoberaniaBridge.LOG.warn("Não deu para desenhar o brilho de {} na passagem", body.getName().getString(), e);
        } finally {
            glowing = false;
        }
        buffers.endBatch();
    }

    private static void drawCircles(Scene scene, Vec3 feet, float partialTick, VertexConsumer out, float strength) {
        float age = scene.age + partialTick, spin = scene.spin + partialTick, open, light = 1, count = 0;
        boolean broken = scene.phase == Phase.BROKEN;
        switch (scene.phase) {
            case CALLING -> {
                open = overshoot(age / OPENS);
                light = Mth.clamp(age / 8, 0, 1);
                count = Mth.clamp(age / scene.lasts, 0, 1);
            }
            case DISSOLVING -> {
                open = 1;
                count = Mth.clamp((scene.lasts - PassageRules.DISSOLVES + age) / scene.lasts, 0, 1);
            }
            case REBUILDING -> {
                float closing = Mth.clamp((age - PassageRules.REBUILDS - STAYS) / CLOSES, 0, 1);
                open = overshoot(age / 6) * (1 - closing * closing);
                light = 1 - closing;
                count = 1;
            }
            case BROKEN -> {
                float part = Mth.clamp(age / SHATTERS, 0, 1);
                open = 1 + 0.5F * part;
                light = 1 - part;
            }
            default -> {
                float part = Mth.clamp(age / CLOSES, 0, 1);
                open = 1 - part * part;
                light = 1 - part * 0.5F;
                count = 1;
            }
        }
        light *= strength;
        if (open <= 0.01F || light <= 0.01F) return;
        int main = broken ? RED : PURPLE, second = broken ? RED : LILAC, gold = broken ? RED : GOLD;
        // Faster as the time comes.
        float turn = spin * 1.1F + count * count * 160, pulse = 0.85F + 0.15F * Mth.sin(spin * 0.25F);
        float ground = scene.ground() * open, over = Math.max(0.95F, scene.ground() * 0.62F) * open, top = scene.top() + 0.45F;

        PoseStack pose = new PoseStack();
        pose.translate(feet.x, feet.y + 0.04, feet.z);
        disc(out, pose, RUNES, ground, turn, main, light);
        disc(out, pose, STAR, ground * 0.76F, -turn * 1.4F, second, light * 0.8F * pulse);

        pose.translate(0, top - 0.04, 0);
        pose.pushPose();
        // Leaning and going round, like a coin about to settle: lying flat it would be a mere line to whoever looks from the side.
        float lean = scene.phase == Phase.CALLING ? 15 : 15 * (1 - Mth.clamp(age / 20, 0, 1));
        pose.mulPose(Axis.YP.rotationDegrees(spin * 2.2F));
        pose.mulPose(Axis.XP.rotationDegrees(lean));
        pose.mulPose(Axis.YP.rotationDegrees(-spin * 2.2F));
        disc(out, pose, RUNES, over, -turn * 1.2F, second, light);
        disc(out, pose, CROWN, over * 0.70F, 0, gold, light * pulse);
        // The time that has gone by, in gold around the edge.
        if (count > 0) band(out, pose, over * 1.14F, count, gold, light);
        pose.popPose();

        // A ring that climbs from one circle to the other, and in the end climbs with what is being undone.
        float missing = scene.missing(partialTick);
        if (missing > 0 && missing < 1) {
            pose.translate(0, scene.cut(partialTick) - top, 0);
            band(out, pose, Math.max(scene.width, scene.size.reach) * 1.35F, 1, gold, light);
        } else if (scene.phase == Phase.CALLING && age > OPENS) {
            float climb = spin * (0.02F + 0.02F * count) % 1;
            pose.translate(0, top * (climb - 1), 0);
            band(out, pose, Mth.lerp(climb, ground, over) * 0.72F, 1, main, light * 0.7F * Mth.sin(climb * Mth.PI));
        }
    }

    /** From nothing to a little too much, and back to one. */
    private static float overshoot(float part) {
        float x = Mth.clamp(part, 0, 1) - 1;
        return 1 + 2.7F * x * x * x + 1.7F * x * x;
    }

    private static void disc(VertexConsumer out, PoseStack pose, int piece, float radius, float angle, int color, float strength) {
        float cos = Mth.cos(angle * Mth.DEG_TO_RAD) * radius, sin = Mth.sin(angle * Mth.DEG_TO_RAD) * radius;
        for (int corner = 0; corner < 4; corner++) {
            int x = corner == 0 || corner == 3 ? -1 : 1, z = corner < 2 ? -1 : 1;
            vertex(out, pose, piece, x * cos - z * sin, x * sin + z * cos, x, z, color, strength);
        }
    }

    /** @param part how much of the way around, starting from the front */
    private static void band(VertexConsumer out, PoseStack pose, float radius, float part, int color, float strength) {
        float size = radius / 0.9F;
        int sides = Mth.ceil(BAND_SIDES * part);
        for (int i = 0; i < sides; i++) {
            float a = i * Mth.TWO_PI / BAND_SIDES, b = Math.min((i + 1F) / BAND_SIDES, part) * Mth.TWO_PI;
            float[][] corners = {{a, BAND_FROM}, {b, BAND_FROM}, {b, BAND_TO}, {a, BAND_TO}};
            for (float[] corner : corners) {
                float x = Mth.sin(corner[0]) * corner[1], z = Mth.cos(corner[0]) * corner[1];
                vertex(out, pose, BAND, x * size, z * size, x, z, color, strength);
            }
        }
    }

    /** @param u from -1 to 1 across the piece, as {@code v} */
    private static void vertex(VertexConsumer out, PoseStack pose, int piece, float x, float z, float u, float v, int color, float strength) {
        int all = (int) (Mth.clamp(strength, 0, 1) * 255) << 24 | color;
        // Half a dot away from the neighbors.
        out.addVertex(pose.last(), x, 0, z).setColor(all).setUv((piece % 2 + 0.5F + u * 0.496F) / 2, (piece / 2 + 0.5F + v * 0.496F) / 2)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    // Seen from inside.

    /** The passage of whoever is looking, when they look through their own eyes and cannot see the body. */
    @Nullable
    private static Scene ofCamera() {
        Minecraft minecraft = Minecraft.getInstance();
        if (SCENES.isEmpty() || minecraft.player == null || !minecraft.options.getCameraType().isFirstPerson()) return null;
        return of(minecraft.player.getId());
    }

    /** The hand goes with the rest. */
    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        Scene scene = ofCamera();
        if (scene != null && scene.missing(event.getPartialTick()) > 0.6F) event.setCanceled(true);
    }

    public static void drawVeil(GuiGraphics graphics, DeltaTracker delta) {
        Scene scene = ofCamera();
        if (scene == null) return;
        float age = scene.age + delta.getGameTimeDeltaPartialTick(false);
        int wide = graphics.guiWidth(), tall = graphics.guiHeight(), soft = tall / 5;
        // Whole at the passage; there it uncovers from the feet up, as the body comes back.
        if (scene.phase == Phase.DISSOLVING) {
            float part = Mth.clamp((age - PassageRules.DISSOLVES + VEIL_IN) / (VEIL_IN - 1), 0, 1);
            if (part <= 0) return;
            int edge = Math.round(Mth.lerp(part, tall, -soft));
            graphics.fillGradient(0, edge, wide, edge + soft, PURPLE, 0xF0 << 24 | 0x1C0733);
            graphics.fill(0, edge + soft, wide, Math.max(tall, edge + soft), 0xF0 << 24 | 0x1C0733);
            graphics.fill(0, edge + soft / 2, wide, edge + soft / 2 + 1, 0x90 << 24 | GOLD);
        } else if (scene.phase == Phase.REBUILDING) {
            float part = Mth.clamp((age - 2) / VEIL_OUT, 0, 1);
            if (part >= 1) return;
            int edge = Math.round(Mth.lerp(part * part, tall + soft, 0));
            graphics.fill(0, 0, wide, edge - soft, 0xF0 << 24 | 0x1C0733);
            graphics.fillGradient(0, edge - soft, wide, edge, 0xF0 << 24 | 0x1C0733, PURPLE);
            graphics.fill(0, edge - soft / 2, wide, edge - soft / 2 + 1, 0x90 << 24 | GOLD);
        }
    }
}
