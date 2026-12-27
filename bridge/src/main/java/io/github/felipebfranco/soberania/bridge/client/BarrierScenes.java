package io.github.felipebfranco.soberania.bridge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.capital.barrier.BarrierBox;
import io.github.felipebfranco.soberania.bridge.network.BarrierTouchPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * What the capital's barrier looks like. At rest, a honeycomb that is barely there, and only up close. When something evil meets it, the
 * cells light up around the spot and the creature comes apart from the feet up, in purple and gold.
 */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID, value = Dist.CLIENT)
public final class BarrierScenes {
    private static final int PURPLE = 0x9B3DFF, LILAC = 0xD9A6FF, GOLD = 0xFFD36B;
    /** The dissolving starts after a flash, and is over a little before the server takes the creature away. */
    private static final float EATEN_FROM = 4, EATEN_UNTIL = BarrierTouchPayload.LASTS - 2;
    private static final int WAVE = 34, RING = 18, SHOT_WAVE = 12;
    /** If the server never takes it away, it goes back to normal. */
    private static final int LET_GO = BarrierTouchPayload.LASTS + 20;
    private static final int MAX = 24, MAX_WAVES = 12;
    private static final int RING_SIDES = 32, RING_STEPS = 5;
    private static final double IDLE_FROM = 12, IDLE_RADIUS = 6;
    private static final int SOUND_EVERY = 3;
    /** In shades of gray: the purple is all ours. Made by arte/gerar_barreira.py. */
    private static final ResourceLocation ENERGY = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "textures/entity/brilho_da_barreira.png");
    private static final ParticleOptions DUST = new DustColorTransitionOptions(new Vector3f(0.61F, 0.24F, 1), new Vector3f(1, 0.83F, 0.42F), 1.1F);
    private static final ParticleOptions SPARK = new DustColorTransitionOptions(new Vector3f(1, 0.83F, 0.42F), new Vector3f(0.61F, 0.24F, 1), 0.7F);
    private static final MultiBufferSource NOTHING = type -> DissolvingBuffers.Nothing.HERE;

    private static final List<Scene> SCENES = new ArrayList<>();
    @Nullable private static BarrierBox walls;
    private static int clock, lastSound;
    /** Drawing the light over the creatures, and not the creatures. */
    private static boolean glowing;

    private static final class Scene {
        final BarrierTouchPayload what;
        final int start = clock;
        @Nullable Entity body;
        final DissolvingBuffers.Size size;
        /** Its mod did not like to be drawn twice. */
        boolean plain;

        Scene(BarrierTouchPayload what) {
            this.what = what;
            size = new DissolvingBuffers.Size(what.height(), what.width() / 2);
        }

        float age(float partialTick) {
            return clock - start + partialTick;
        }

        /** How much of it is gone, from 0 to 1. */
        float eaten(float partialTick) {
            return Mth.clamp((age(partialTick) - EATEN_FROM) / (EATEN_UNTIL - EATEN_FROM), 0, 1);
        }

        float cut(float partialTick) {
            return Mth.lerp(eaten(partialTick), size.bottom, size.top + 0.05F);
        }

        /** The longest it is, to any side. */
        float span() {
            return Math.max(size.top - size.bottom, size.reach * 2);
        }
    }

    private BarrierScenes() {}

    // What the server says.

    public static void setWalls(@Nullable BarrierBox box) {
        walls = box;
    }

    public static void play(BarrierTouchPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !BridgeConfig.BARRIER_EFFECTS.get()) return;
        if (SCENES.size() >= MAX) SCENES.removeFirst();
        Scene scene = new Scene(payload);
        if (payload.creature()) scene.body = level.getEntity(payload.body());
        if (scene.body instanceof LivingEntity living) still(living);
        SCENES.add(scene);
        if (clock - lastSound < SOUND_EVERY) return;
        lastSound = clock;
        Vec3 at = payload.contact();
        float size = Mth.clamp(Math.max(payload.width(), payload.height()) / 6, 0, 1);
        if (payload.creature()) level.playLocalSound(at.x, at.y, at.z, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 0.6F + size * 0.4F, 1.7F - size * 0.5F, false);
        level.playLocalSound(at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 0.8F, 1.3F, false);
    }

    /** Stops halfway through a step, without trembling between this moment and the one before. */
    private static void still(LivingEntity body) {
        body.setDeltaMovement(Vec3.ZERO);
        body.yBodyRotO = body.yBodyRot;
        body.yHeadRotO = body.yHeadRot;
        body.oAttackAnim = body.attackAnim;
        body.walkAnimation.update(0, 1);
        body.walkAnimation.update(0, 1);
    }

    // As time goes by.

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        SCENES.clear();
        walls = null;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || Minecraft.getInstance().isPaused()) return;
        clock++;
        if (SCENES.isEmpty()) return;
        SCENES.removeIf(scene -> clock - scene.start > (scene.what.creature() ? LET_GO : SHOT_WAVE));
        for (Scene scene : SCENES) scatter(level, scene);
    }

    /** Frozen here too, or it would keep walking in place. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTurn(EntityTickEvent.Pre event) {
        if (SCENES.isEmpty() || !event.getEntity().level().isClientSide()) return;
        Scene scene = of(event.getEntity());
        if (scene == null) return;
        event.setCanceled(true);
        // What is seen comes a few steps behind the server: it still has to get to where it was caught.
        scene.body.setPos(scene.body.position().lerp(scene.what.spot(), 0.5));
    }

    public static boolean isDissolving(Entity entity) {
        return !SCENES.isEmpty() && of(entity) != null;
    }

    @Nullable
    private static Scene of(Entity entity) {
        for (Scene scene : SCENES) if (scene.body == entity) return scene;
        return null;
    }

    private static void scatter(ClientLevel level, Scene scene) {
        BarrierTouchPayload what = scene.what;
        RandomSource random = level.random;
        int age = clock - scene.start;
        if (!what.creature()) {
            if (age == 1) for (int i = 0; i < 6; i++) level.addParticle(SPARK, what.contact().x, what.contact().y, what.contact().z, spread(random), spread(random), spread(random));
            return;
        }
        if (age > EATEN_UNTIL + 1) return;
        // Off the edge that is being eaten.
        float cut = scene.cut(0), wide = Math.max(what.width(), scene.size.reach);
        int count = Mth.clamp(Math.round(3 + wide * wide * 2), 4, 26);
        for (int i = 0; i < count; i++) {
            double x = what.spot().x + (random.nextFloat() - 0.5) * wide, z = what.spot().z + (random.nextFloat() - 0.5) * wide;
            level.addParticle(random.nextInt(3) == 0 ? SPARK : DUST, x, what.spot().y + cut + random.nextFloat() * 0.25, z, spread(random), 0.6 + random.nextFloat(), spread(random));
        }
    }

    private static double spread(RandomSource random) {
        return (random.nextFloat() - 0.5) * 1.2;
    }

    // How it is drawn.

    /** From the entity dispatcher: what a creature is to be drawn on. */
    public static MultiBufferSource dissolving(Entity entity, MultiBufferSource buffers, PoseStack pose, double x, double y, double z, float partialTick) {
        if (SCENES.isEmpty()) return buffers;
        Scene scene = of(entity);
        if (scene == null) return buffers;
        float eaten = scene.eaten(partialTick);
        if (eaten >= 1) return NOTHING;
        float tint = Mth.clamp(scene.age(partialTick) / EATEN_FROM, 0, 1);
        float rim = Mth.clamp(scene.span() * 0.07F, 0.08F, 0.9F);
        RenderType glow = glowing ? RenderType.energySwirl(ENERGY, scene.age(partialTick) * 0.01F % 1, scene.age(partialTick) * 0.01F % 1) : null;
        // Whole until the cut starts to climb, and that is when it is measured.
        return new DissolvingBuffers(buffers, pose.last(), x, y, z, eaten > 0 ? scene.cut(partialTick) : -1000, tint, rim, glow, eaten > 0 || glowing ? null : scene.size);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) drawGlow(event);
        else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) drawWalls(event);
    }

    private static void drawGlow(RenderLevelStageEvent event) {
        if (SCENES.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        for (Scene scene : SCENES) {
            Entity body = scene.body;
            if (body == null || scene.plain || body.isRemoved() || body.level() != minecraft.level || scene.eaten(partialTick) >= 1
                || !event.getFrustum().isVisible(body.getBoundingBoxForCulling().inflate(1))) continue;
            Vec3 at = body.getPosition(partialTick).subtract(camera);
            glowing = true;
            try {
                minecraft.getEntityRenderDispatcher().render(body, at.x, at.y, at.z, Mth.lerp(partialTick, body.yRotO, body.getYRot()), partialTick, new PoseStack(), buffers, LightTexture.FULL_BRIGHT);
            } catch (RuntimeException e) {
                scene.plain = true;
                SoberaniaBridge.LOG.warn("Não deu para desenhar o brilho de {} na barreira", body.getType(), e);
            } finally {
                glowing = false;
            }
        }
        buffers.endBatch();
    }

    private static void drawWalls(RenderLevelStageEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        Vec3 camera = event.getCamera().getPosition();
        BarrierBox near = walls != null && level.dimension() == Level.OVERWORLD && BridgeConfig.BARRIER_EFFECTS.get()
            && Math.abs(walls.gap(camera.x, camera.z)) < IDLE_FROM ? walls : null;
        if (near == null && SCENES.isEmpty()) return;
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer light = buffers.getBuffer(BarrierLight.TYPE);
        if (near != null) drawIdle(light, near, camera, clock + partialTick);
        int first = Math.max(0, SCENES.size() - MAX_WAVES);
        for (Scene scene : SCENES.subList(first, SCENES.size())) drawTouch(light, scene, camera, scene.age(partialTick));
        buffers.endBatch(BarrierLight.TYPE);
    }

    /** Barely there, breathing, around the point of the wall closest to the eyes. */
    private static void drawIdle(VertexConsumer light, BarrierBox box, Vec3 camera, float time) {
        BarrierBox.Contact spot = box.nearestWall(camera.x, camera.y, camera.z);
        Wall wall = new Wall(new Vec3(spot.x(), spot.y(), spot.z()), spot.side(), camera);
        double distance = Math.abs(box.gap(camera.x, camera.z));
        double strength = 0.11 * (1 - distance / IDLE_FROM);
        HexCells.around(wall.u, wall.v, IDLE_RADIUS, (u, v, away, row, column) -> {
            // Each cell at its own pace.
            double breath = 0.55 + 0.45 * Math.sin(time * 0.05 + row * 1.7 + column * 2.3);
            wall.rim(light, u, v, 1, 0.05, PURPLE, strength * breath * (1 - away / IDLE_RADIUS));
        });
    }

    private static void drawTouch(VertexConsumer light, Scene scene, Vec3 camera, float age) {
        BarrierTouchPayload what = scene.what;
        boolean born = what.side() == BarrierBox.Side.NONE;
        // A creature crosses with its feet at the contact, and the light comes from its middle.
        double raise = what.creature() ? born ? 0.05 : (scene.size.top + scene.size.bottom) / 2 : 0;
        Wall wall = new Wall(what.contact().add(0, raise, 0), what.side(), camera);
        double radius = what.creature() ? HexCells.radius(scene.span()) : 1.8;
        int lasts = what.creature() ? WAVE : SHOT_WAVE;
        if (age < lasts) {
            // A big one lights up big cells, and not a thousand small ones.
            double scale = HexCells.scale(radius);
            HexCells.around(wall.u / scale, wall.v / scale, radius / scale, (u, v, away, row, column) -> {
                float lit = HexCells.wave(away, age, lasts, radius / scale);
                if (lit <= 0.01F) return;
                wall.fill(light, u * scale, v * scale, scale, PURPLE, lit * 0.38);
                wall.rim(light, u * scale, v * scale, scale, 0.09, lit > 0.6F ? GOLD : LILAC, lit * 0.85);
            });
        }
        if (what.creature() && age < RING) {
            double part = age / RING;
            wall.ring(light, Mth.lerp(1 - (1 - part) * (1 - part), 0.2, Mth.clamp(scene.span() * 0.65, 1.2, 14)), (0.16 * (1 - part) + 0.04) * HexCells.scale(radius), 1 - part);
        }
    }

    /** A flat place in the world to draw on: a wall of the barrier, or the ground under one that was born inside. */
    private static final class Wall {
        private static final PoseStack.Pose POSE = new PoseStack().last();
        private final BarrierBox.Side side;
        private final Vec3 at, camera;
        /** Where the spot is, in the wall's own measures. */
        final double u, v;

        Wall(Vec3 at, BarrierBox.Side side, Vec3 camera) {
            this.at = at;
            this.side = side;
            this.camera = camera;
            u = side == BarrierBox.Side.WEST || side == BarrierBox.Side.EAST ? at.z : at.x;
            v = side == BarrierBox.Side.NONE ? at.z : at.y;
        }

        private void corner(VertexConsumer light, double u, double v, int color, double strength) {
            double x = switch (side) {
                case WEST, EAST -> at.x;
                default -> u;
            };
            double y = side == BarrierBox.Side.NONE ? at.y : v;
            double z = switch (side) {
                case WEST, EAST -> u;
                case NONE -> v;
                default -> at.z;
            };
            light.addVertex(POSE, (float) (x - camera.x), (float) (y - camera.y), (float) (z - camera.z))
                .setColor(Mth.clamp((int) (strength * 255), 0, 255) << 24 | color);
        }

        void fill(VertexConsumer light, double u, double v, double scale, int color, double strength) {
            double size = HexCells.SIZE * 0.97 * scale - 0.09 * scale;
            // Two quads make a hexagon, up to the rim.
            for (int[] quad : new int[][] {{0, 1, 2, 3}, {3, 4, 5, 0}})
                for (int i : quad) corner(light, u + HexCells.CORNERS[i][0] * size, v + HexCells.CORNERS[i][1] * size, color, strength);
        }

        void rim(VertexConsumer light, double u, double v, double scale, double thick, int color, double strength) {
            if (strength * 255 < 1) return;
            double outer = HexCells.SIZE * 0.97 * scale, inner = outer - thick * scale;
            for (int i = 0; i < 6; i++) {
                double[] a = HexCells.CORNERS[i], b = HexCells.CORNERS[(i + 1) % 6];
                corner(light, u + a[0] * outer, v + a[1] * outer, color, strength);
                corner(light, u + b[0] * outer, v + b[1] * outer, color, strength);
                corner(light, u + b[0] * inner, v + b[1] * inner, color, strength);
                corner(light, u + a[0] * inner, v + a[1] * inner, color, strength);
            }
        }

        /**
         * A band of light, golden in the middle, that fades to purple on both sides. It fades in steps of one colour each: some shader packs, Complementary
         * among them, paint a whole triangle with the colour of one corner, and a smooth fade would come out as a row of teeth.
         */
        void ring(VertexConsumer light, double radius, double thick, double strength) {
            for (int step = 0; step < RING_STEPS; step++) {
                double middle = (step + 0.5) / RING_STEPS, shine = strength * (1 - middle);
                if (shine * 255 < 1) continue;
                int color = FastColor.ARGB32.lerp((float) middle, GOLD, PURPLE) & 0xFFFFFF;
                for (int way = -1; way <= 1; way += 2) {
                    double near = Math.max(0, radius + way * thick * 2.5 * step / RING_STEPS), far = Math.max(0, radius + way * thick * 2.5 * (step + 1) / RING_STEPS);
                    for (int i = 0; i < RING_SIDES; i++) {
                        double a = i * Math.PI * 2 / RING_SIDES, b = (i + 1) * Math.PI * 2 / RING_SIDES;
                        corner(light, u + Math.cos(a) * near, v + Math.sin(a) * near, color, shine);
                        corner(light, u + Math.cos(b) * near, v + Math.sin(b) * near, color, shine);
                        corner(light, u + Math.cos(b) * far, v + Math.sin(b) * far, color, shine);
                        corner(light, u + Math.cos(a) * far, v + Math.sin(a) * far, color, shine);
                    }
                }
            }
        }
    }
}
