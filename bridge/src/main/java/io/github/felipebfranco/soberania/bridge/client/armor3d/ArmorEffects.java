package io.github.felipebfranco.soberania.bridge.client.armor3d;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.client.armor3d.ArmorShape.Move;
import io.github.felipebfranco.soberania.bridge.client.armor3d.ArmorShape.Piece;
import io.github.felipebfranco.soberania.bridge.network.MetalEffectPayload;
import io.github.felipebfranco.soberania.bridge.tiers.RoyalMetal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** What the powers throw into the world. All of it is made of the very crystals and rays of the armor, that fly, stand or scatter. */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID, value = Dist.CLIENT)
public final class ArmorEffects {
    private static final int MOST = 240;
    private static final DustParticleOptions[] DUST = {new DustParticleOptions(new Vector3f(1, 0.45F, 0.1F), 1), new DustParticleOptions(new Vector3f(0.45F, 0.7F, 1), 0.9F), new DustParticleOptions(new Vector3f(1, 0.85F, 0.35F), 1)};

    /** One of the loose parts of an armor, by itself, with its middle at the origin. */
    private record Loose(Piece piece, float middle, ResourceLocation texture) {}

    /** One of them on its way. Lives {@code life} ticks, from {@code wait} on. */
    private static final class Blade {
        final int metal, life;
        final Vec3 from, to;
        final Quaternionf turn;
        final float size, spin;
        final boolean trail, stands;
        int age;

        Blade(int metal, Vec3 from, Vec3 to, Vec3 points, float size, float spin, int wait, int life, boolean trail, boolean stands) {
            this.metal = metal;
            this.from = from;
            this.to = to;
            this.size = size;
            this.spin = spin;
            this.life = life;
            this.trail = trail;
            this.stands = stands;
            age = -wait;
            turn = new Quaternionf().rotationTo(new Vector3f(0, -1, 0), points.toVector3f().normalize());
        }
    }

    private static final Loose[] LOOSE = new Loose[RoyalMetal.values().length];
    private static final List<Blade> BLADES = new ArrayList<>();
    private static int nextShot;

    private ArmorEffects() {}

    static DustParticleOptions dust(int metal) {
        return DUST[metal];
    }

    public static void play(MetalEffectPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || BLADES.size() > MOST || payload.metal() < 0 || payload.metal() >= LOOSE.length) return;
        // The Stiflerita throws nothing.
        int metal = Math.max(payload.metal(), RoyalMetal.VELARITA.ordinal());
        Vec3 at = new Vec3(payload.at());
        Entity who = level.getEntity(payload.who());
        RandomSource random = level.random;
        switch (payload.what()) {
            case MetalEffectPayload.SHOT -> {
                if (who == null) return;
                float turn = nextShot++ * Mth.TWO_PI * 3 / 7;
                Vec3 from = who.position().add(new Vec3(Mth.cos(turn) * 0.9, 1.3 + Mth.sin(turn) * 0.7, -0.5).scale(who instanceof net.minecraft.world.entity.LivingEntity body ? body.getScale() : 1)
                    .yRot(-(who instanceof net.minecraft.world.entity.LivingEntity body ? body.yBodyRot : who.getYRot()) * Mth.DEG_TO_RAD));
                Vec3 way = at.subtract(from);
                if (way.lengthSqr() < 0.01) return;
                BLADES.add(new Blade(metal, from, at, way, 1, 0, 0, Math.max(3, (int) (way.length() / 2.5)), true, false));
            }
            case MetalEffectPayload.CRYSTAL -> {
                BLADES.add(new Blade(metal, at.add(0, 0.9, 0), at.add(0, 0.9, 0), new Vec3(0, 1, 0), 2.6F, 0.12F, 0, 22, false, true));
                for (int i = 0; i < 5; i++) {
                    float turn = i * Mth.TWO_PI / 5 + 0.4F;
                    Vec3 aside = new Vec3(Mth.cos(turn), 0, Mth.sin(turn)), foot = at.add(aside.scale(0.38)).add(0, 0.4, 0);
                    BLADES.add(new Blade(metal, foot, foot, aside.scale(0.6).add(0, 1, 0), 1.4F + 0.3F * (i % 2), 0, i / 2, 22 - i / 2, false, true));
                }
            }
            case MetalEffectPayload.BURST -> {
                BLADES.removeIf(blade -> blade.stands && blade.from.distanceToSqr(at) < 4);
                scatter(random, metal, at.add(0, 0.8, 0), 18, 0.2, 3, 1.1F, 9);
                crumbs(level, metal, at.add(0, 0.9, 0), 40, 0.6);
                level.addParticle(ParticleTypes.FLASH, at.x, at.y + 0.9, at.z, 0, 0, 0);
            }
            case MetalEffectPayload.SHIELD -> {
                Vec3 middle = who == null ? at.add(0, 1, 0) : who.getBoundingBox().getCenter();
                for (int i = 0; i < 14; i++) {
                    float turn = i * Mth.TWO_PI / 7 + (i > 6 ? 0.45F : 0);
                    Vec3 aside = new Vec3(Mth.cos(turn), 0, Mth.sin(turn)), from = middle.add(aside.scale(0.85)).add(0, i > 6 ? 0.45 : -0.35, 0);
                    BLADES.add(new Blade(metal, from, from.add(aside.scale(2.2)), aside.scale(0.25).add(0, 1, 0), 1.5F, 0, 0, 10, false, false));
                }
                crumbs(level, metal, middle, 24, 0.9);
            }
            case MetalEffectPayload.DECREE -> {
                Vec3 middle = at.add(0, 1.1, 0);
                scatter(random, metal, middle, 48, 0.6, 8, 2.2F, 22);
                for (int i = 0; i < 24; i++) {
                    float turn = i * Mth.TWO_PI / 24;
                    Vec3 aside = new Vec3(Mth.cos(turn), 0, Mth.sin(turn)), from = at.add(aside).add(0, 0.5, 0);
                    BLADES.add(new Blade(metal, from, from.add(aside.scale(7)), new Vec3(0, 1, 0), 2.4F, 0, 3, 20, false, false));
                    level.addParticle(ParticleTypes.END_ROD, at.x + aside.x, at.y + 0.3, at.z + aside.z, aside.x * 0.35, 0.08, aside.z * 0.35);
                    level.addParticle(ParticleTypes.END_ROD, at.x + aside.x * 0.4, at.y + i * 0.3, at.z + aside.z * 0.4, 0, 0.12, 0);
                }
                crumbs(level, metal, middle, 60, 1.6);
                level.addParticle(ParticleTypes.FLASH, middle.x, middle.y, middle.z, 0, 0, 0);
            }
            default -> {}
        }
    }

    private static void scatter(RandomSource random, int metal, Vec3 at, int many, double from, double to, float size, int life) {
        for (int i = 0; i < many; i++) {
            // Evenly over a ball.
            double up = 1 - 2 * (i + 0.5) / many, wide = Math.sqrt(1 - up * up), turn = i * 2.399963;
            Vec3 way = new Vec3(Math.cos(turn) * wide, up, Math.sin(turn) * wide);
            BLADES.add(new Blade(metal, at.add(way.scale(from)), at.add(way.scale(to * (0.75 + 0.25 * random.nextDouble()))), way, size, 0, 0, life, false, false));
        }
    }

    private static void crumbs(ClientLevel level, int metal, Vec3 at, int many, double wide) {
        ParticleOptions crumb = new BlockParticleOption(ParticleTypes.BLOCK, (metal == 2 ? Blocks.GOLD_BLOCK : Blocks.AMETHYST_BLOCK).defaultBlockState());
        for (int i = 0; i < many; i++) {
            Vec3 aside = new Vec3(level.random.nextGaussian(), level.random.nextGaussian(), level.random.nextGaussian()).scale(wide * 0.5);
            level.addParticle(i % 2 == 0 ? crumb : DUST[metal], at.x + aside.x, at.y + aside.y, at.z + aside.z, aside.x * 0.3, aside.y * 0.3, aside.z * 0.3);
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (BLADES.isEmpty() || minecraft.isPaused()) return;
        if (minecraft.level == null) {
            BLADES.clear();
            return;
        }
        BLADES.removeIf(blade -> {
            if (++blade.age < blade.life) {
                if (blade.trail) {
                    for (int i = 0; i < 3; i++) {
                        Vec3 at = blade.from.lerp(blade.to, (blade.age - i / 3.0) / blade.life);
                        minecraft.level.addParticle(DUST[blade.metal], at.x, at.y, at.z, 0, 0, 0);
                    }
                }
                return false;
            }
            if (blade.trail) crumbs(minecraft.level, blade.metal, blade.to, 8, 0.4);
            return true;
        });
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        BLADES.clear();
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || BLADES.isEmpty()) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        PoseStack pose = new PoseStack();
        for (Blade blade : BLADES) {
            float age = blade.age + partial;
            if (age < 0) continue;
            Loose loose = loose(blade.metal);
            float done = Mth.clamp(age / blade.life, 0, 1);
            // What flies at somebody goes straight; what scatters slows down.
            Vec3 at = blade.from.lerp(blade.to, blade.trail ? done : 1 - (1 - done) * (1 - done)).subtract(camera);
            float size = blade.size * (blade.stands ? Math.min(1, age / 4) : blade.trail ? 1 : 1 - done * done);
            if (size <= 0.02F) continue;
            float shake = blade.stands ? 0.05F * done * done * Mth.sin(age * 3) : 0;
            pose.pushPose();
            pose.translate(at.x + shake, at.y, at.z - shake);
            pose.mulPose(blade.turn);
            pose.mulPose(new Quaternionf().rotationY(blade.spin * age));
            pose.scale(size, size, size);
            pose.translate(0, -loose.middle / 16, 0);
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(loose.texture));
            loose.piece.part().render(pose, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            if (loose.piece.light() != null) loose.piece.light().render(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(loose.texture)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        for (Loose loose : LOOSE) {
            if (loose == null) continue;
            buffers.endBatch(RenderType.entityCutoutNoCull(loose.texture));
            buffers.endBatch(RenderType.entityTranslucentEmissive(loose.texture));
        }
    }

    private static Loose loose(int metal) {
        if (LOOSE[metal] == null) {
            String id = RoyalMetal.values()[metal].id;
            Move move = metal == 2 ? Move.HALO : Move.ORBITA;
            Piece piece = List.of("peitoral", "elmo").stream().flatMap(slot -> ArmorShape.of(id, slot).pieces().stream()).filter(one -> one.move() == move).findFirst().orElseThrow();
            float[] span = {Float.MAX_VALUE, -Float.MAX_VALUE};
            piece.part().setPos(0, 0, 0);
            piece.part().setRotation(0, 0, 0);
            piece.part().visit(new PoseStack(), (at, path, index, cube) -> {
                span[0] = Math.min(span[0], cube.minY);
                span[1] = Math.max(span[1], cube.maxY);
            });
            LOOSE[metal] = new Loose(piece, (span[0] + span[1]) / 2, ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "textures/models/armor/" + id + ".png"));
        }
        return LOOSE[metal];
    }
}
