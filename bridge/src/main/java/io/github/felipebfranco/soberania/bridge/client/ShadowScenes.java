package io.github.felipebfranco.soberania.bridge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.network.ShadowScenePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * How a shadow comes and goes. Coming, its owner's own shadow stretches along the ground, pools, and the creature rises out of it. Going,
 * the creature comes apart in dark smoke as it sinks, and the stain runs back to its owner's feet.
 */
public final class ShadowScenes {
    private static final int STRETCH = 10, RISE_FROM = 6, RISE_UNTIL = 30, RISE_END = 42;
    private static final int SINK = 16, RUN_FROM = 10, RUN_UNTIL = 30;
    private static final int STEPS = 12, SIDES = 20;
    /** Off the ground just enough not to flicker. */
    private static final float LIFT = 0.03F;
    private static final int DARK = 0x0B0613;
    private static final int MAX = 64;

    private static final List<Scene> SCENES = new ArrayList<>();
    private static int clock;

    private static final class Scene {
        final ShadowScenePayload what;
        final int start = clock;
        /** The ground between the two, from the owner to the spot. */
        final Vec3[] path = new Vec3[STEPS + 1];
        /** The creature: the one of the world when it comes, what is left of it when it goes. */
        @Nullable Entity body;

        Scene(ShadowScenePayload what) {
            this.what = what;
        }

        float age(float partialTick) {
            return clock - start + partialTick;
        }

        int end() {
            return what.rising() ? RISE_END : RUN_UNTIL + 2;
        }
    }

    private ShadowScenes() {}

    public static void play(ShadowScenePayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        if (SCENES.size() >= MAX) SCENES.removeFirst();
        // Called back before it was all the way up.
        SCENES.removeIf(scene -> scene.what.body() == payload.body());
        Scene scene = new Scene(payload);
        // Still here: the server says goodbye before taking it away.
        if (!payload.rising()) scene.body = level.getEntity(payload.body());
        layPath(level, scene);
        SCENES.add(scene);
    }

    static void clear() {
        SCENES.clear();
    }

    static void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || Minecraft.getInstance().isPaused()) return;
        clock++;
        if (SCENES.isEmpty()) return;
        SCENES.removeIf(scene -> clock - scene.start > scene.end());
        for (Scene scene : SCENES) {
            layPath(level, scene);
            smoke(level, scene);
        }
    }

    /** The owner walks while it happens. */
    private static void layPath(ClientLevel level, Scene scene) {
        Entity owner = level.getEntity(scene.what.owner());
        Vec3 spot = scene.what.spot();
        Vec3 feet = owner == null ? spot : owner.position();
        for (int i = 0; i <= STEPS; i++) {
            Vec3 point = feet.lerp(spot, i / (double) STEPS);
            scene.path[i] = new Vec3(point.x, ground(level, point), point.z);
        }
    }

    private static double ground(ClientLevel level, Vec3 point) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy = 1; dy >= -3; dy--) {
            pos.set(point.x, point.y + dy, point.z);
            double floor = level.getBlockFloorHeight(pos);
            if (Double.isFinite(floor) && pos.getY() + floor <= point.y + 1.1) return pos.getY() + floor;
        }
        return point.y;
    }

    private static void smoke(ClientLevel level, Scene scene) {
        RandomSource random = level.random;
        int age = clock - scene.start;
        ShadowScenePayload what = scene.what;
        Vec3 spot = scene.path[STEPS];
        if (what.rising()) {
            if (age < RISE_FROM || age > RISE_UNTIL) return;
            for (int i = 0; i < 3; i++) puff(level, spot.x + side(random, what.width()), spot.y + 0.1, spot.z + side(random, what.width()), 0.02);
            return;
        }
        if (age <= SINK) {
            // From the ground up to where the sinking body still reaches.
            float left = what.height() * (1 - age / (float) SINK);
            int count = Mth.clamp(Math.round(what.width() * what.height() * 3), 3, 16);
            for (int i = 0; i < count; i++) puff(level, spot.x + side(random, what.width()), spot.y + random.nextFloat() * (left + 0.2F), spot.z + side(random, what.width()), 0);
        }
        if (age >= RUN_FROM && age <= RUN_UNTIL) {
            Vec3 head = along(scene, 1 - (age - RUN_FROM) / (float) (RUN_UNTIL - RUN_FROM));
            for (int i = 0; i < 3; i++) puff(level, head.x + side(random, 0.5F), head.y + 0.1, head.z + side(random, 0.5F), 0);
        }
    }

    private static double side(RandomSource random, float width) {
        return (random.nextFloat() - 0.5) * Math.max(0.5F, width);
    }

    private static void puff(ClientLevel level, double x, double y, double z, double up) {
        level.addParticle(level.random.nextInt(3) == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, x, y, z, 0, up, 0);
    }

    private static Vec3 along(Scene scene, float part) {
        float at = Mth.clamp(part, 0, 1) * STEPS;
        int step = Math.min(STEPS - 1, (int) at);
        return scene.path[step].lerp(scene.path[step + 1], at - step);
    }

    /** How deep in the ground a creature that is still coming out is. */
    public static double depthOf(Entity entity, float partialTick) {
        if (SCENES.isEmpty()) return 0;
        for (Scene scene : SCENES) {
            if (!scene.what.rising() || scene.what.body() != entity.getId()) continue;
            // The creatures drawn on screens have numbers of their own.
            if (scene.body == null && entity.level().getEntity(entity.getId()) == entity) scene.body = entity;
            if (scene.body != entity) continue;
            return (1 - smooth((scene.age(partialTick) - RISE_FROM) / (RISE_UNTIL - RISE_FROM))) * (entity.getBbHeight() * 1.2 + 0.3);
        }
        return 0;
    }

    private static float smooth(float part) {
        float x = Mth.clamp(part, 0, 1);
        return x * x * (3 - 2 * x);
    }

    static void draw(RenderLevelStageEvent event) {
        if (SCENES.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        for (Scene scene : SCENES) if (!scene.what.rising() && scene.body != null) drawSinking(minecraft, scene, camera, partialTick, buffers);

        PoseStack.Pose pose = new PoseStack().last();
        VertexConsumer ink = buffers.getBuffer(RenderType.debugQuads());
        for (Scene scene : SCENES) {
            float age = scene.age(partialTick);
            float pool = Math.max(0.6F, scene.what.width() * 0.75F);
            if (scene.what.rising()) {
                float reach = smooth(age / STRETCH);
                float fade = 1 - smooth((age - RISE_UNTIL) / (RISE_END - RISE_UNTIL));
                drawTrail(ink, pose, scene, camera, 0, reach, pool, fade);
                if (age > STRETCH / 2F) drawPool(ink, pose, scene.path[STEPS], camera, pool * smooth((age - STRETCH / 2F) / STRETCH), fade);
            } else {
                float run = smooth((age - RUN_FROM) / (RUN_UNTIL - RUN_FROM));
                float swell = smooth(age / 5);
                Vec3 head = along(scene, 1 - run);
                drawTrail(ink, pose, scene, camera, 0, 1 - run, pool * (1 - run * 0.6F), swell * (1 - run * 0.5F));
                drawPool(ink, pose, head, camera, pool * swell * (1 - run * 0.75F), 1);
            }
        }
        buffers.endBatch(RenderType.debugQuads());
    }

    private static void drawSinking(Minecraft minecraft, Scene scene, Vec3 camera, float partialTick, MultiBufferSource.BufferSource buffers) {
        Entity body = scene.body;
        float age = scene.age(partialTick);
        if (body == null || age >= SINK || body.level() != minecraft.level) return;
        double sunk = smooth(age / SINK) * (scene.what.height() * 1.2 + 0.3);
        // For one frame the world may still be drawing it too.
        if (!body.isRemoved()) return;
        Vec3 spot = scene.what.spot();
        try {
            minecraft.getEntityRenderDispatcher().render(body, spot.x - camera.x, spot.y - camera.y - sunk, spot.z - camera.z, body.getYRot(), 1,
                new PoseStack(), buffers, LevelRenderer.getLightColor(body.level(), BlockPos.containing(spot.add(0, 0.5, 0))));
            buffers.endBatch();
        } catch (RuntimeException e) {
            scene.body = null;
            SoberaniaBridge.LOG.warn("Não deu para desenhar {} voltando para a sombra", body.getType(), e);
        }
    }

    /** A strip along the ground, thin at the owner's feet and as wide as the pool at the other end, that fades at both sides. */
    private static void drawTrail(VertexConsumer ink, PoseStack.Pose pose, Scene scene, Vec3 camera, float from, float until, float wide, float strength) {
        Vec3 all = scene.path[STEPS].subtract(scene.path[0]);
        double length = Math.sqrt(all.x * all.x + all.z * all.z);
        if (length < 0.3 || until <= from || strength <= 0) return;
        double sideX = -all.z / length, sideZ = all.x / length;
        for (int i = 0; i < STEPS; i++) {
            float a = Math.max(from, i / (float) STEPS), b = Math.min(until, (i + 1) / (float) STEPS);
            if (b <= a) continue;
            Vec3 p = along(scene, a), q = along(scene, b);
            double w0 = Mth.lerp(a, 0.25, wide * 0.8), w1 = Mth.lerp(b, 0.25, wide * 0.8);
            int alpha = alpha(0.8F * strength);
            for (int side = -1; side <= 1; side += 2) {
                corner(ink, pose, p, camera, 0, 0, alpha);
                corner(ink, pose, p, camera, sideX * w0 * side, sideZ * w0 * side, 0);
                corner(ink, pose, q, camera, sideX * w1 * side, sideZ * w1 * side, 0);
                corner(ink, pose, q, camera, 0, 0, alpha);
            }
        }
    }

    private static void drawPool(VertexConsumer ink, PoseStack.Pose pose, Vec3 center, Vec3 camera, float radius, float strength) {
        if (radius <= 0.02F || strength <= 0) return;
        int alpha = alpha(0.92F * strength);
        for (int i = 0; i < SIDES; i++) {
            double a = i * Math.PI * 2 / SIDES, b = (i + 1) * Math.PI * 2 / SIDES;
            // An uneven edge, that moves a little.
            double r0 = radius * edge(i), r1 = radius * edge((i + 1) % SIDES);
            double inner = 0.65;
            corner(ink, pose, center, camera, 0, 0, alpha);
            corner(ink, pose, center, camera, 0, 0, alpha);
            corner(ink, pose, center, camera, Math.cos(a) * r0 * inner, Math.sin(a) * r0 * inner, alpha);
            corner(ink, pose, center, camera, Math.cos(b) * r1 * inner, Math.sin(b) * r1 * inner, alpha);
            corner(ink, pose, center, camera, Math.cos(b) * r1 * inner, Math.sin(b) * r1 * inner, alpha);
            corner(ink, pose, center, camera, Math.cos(a) * r0 * inner, Math.sin(a) * r0 * inner, alpha);
            corner(ink, pose, center, camera, Math.cos(a) * r0, Math.sin(a) * r0, 0);
            corner(ink, pose, center, camera, Math.cos(b) * r1, Math.sin(b) * r1, 0);
        }
    }

    private static double edge(int corner) {
        return 1 + 0.12 * Math.sin(corner * 2.4 + clock * 0.25) + 0.08 * Math.cos(corner * 4.1);
    }

    private static int alpha(float strength) {
        return Mth.clamp((int) (strength * 255), 0, 255);
    }

    private static void corner(VertexConsumer ink, PoseStack.Pose pose, Vec3 point, Vec3 camera, double dx, double dz, int alpha) {
        ink.addVertex(pose, (float) (point.x + dx - camera.x), (float) (point.y + LIFT - camera.y), (float) (point.z + dz - camera.z)).setColor(alpha << 24 | DARK);
    }
}
