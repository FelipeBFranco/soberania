package io.github.felipebfranco.soberania.companheiros.entity;

import io.github.felipebfranco.soberania.companheiros.CompanionConfig;
import io.github.felipebfranco.soberania.companheiros.CompanionContent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Hovers by the disc for a moment, then chases its target. The ones of the temple only fall on a spot, point down; there the mark on
 * the ground is what hurts. Lives a few seconds and is never saved.
 */
public class LightBlade extends Projectile implements GeoEntity {
    private static final int LIFE = 80;
    private static final double SPEED = 1.1;
    private static final int FALL = 5, STUCK = 10;
    private static final double DROP = 12;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** Server only. */
    @Nullable
    private LivingEntity target;
    @Nullable
    private Vec3 ground;
    private float side;
    private int delay;
    /** Client only: where the server says it is, and in how many ticks to get there. */
    private double toX, toY, toZ;
    private float toYaw, toPitch;
    private int steps;

    public LightBlade(EntityType<? extends LightBlade> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** side goes from -1 to 1 along the fan; delay is how long it hovers. */
    LightBlade(Guardian guardian, LivingEntity target, float side, int delay) {
        this(CompanionContent.BLADE.get(), guardian.level());
        setOwner(guardian);
        this.target = target;
        this.side = side;
        this.delay = delay;
        setPos(hoverSpot(guardian));
        face(aim(target).subtract(position()));
        setOldPosAndRot();
    }

    /** Hits the ground after this many ticks. */
    LightBlade(SunBoss boss, Vec3 ground, int delay) {
        this(CompanionContent.BLADE.get(), boss.level());
        setOwner(boss);
        this.ground = ground;
        this.delay = delay;
        setPos(ground.add(0, DROP, 0));
        setXRot(90);
        setOldPosAndRot();
    }

    private static Vec3 aim(LivingEntity target) {
        return target.position().add(0, target.getBbHeight() * 0.55, 0);
    }

    private Vec3 hoverSpot(Guardian guardian) {
        float yaw = guardian.yBodyRot * Mth.DEG_TO_RAD;
        double out = side * 1.3, up = 0.9 - 0.5 * side * side;
        return guardian.disc().add(Mth.cos(yaw) * out, up, Mth.sin(yaw) * out);
    }

    private void face(Vec3 way) {
        setYRot((float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG));
        setXRot((float) (Mth.atan2(-way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            if (steps > 0) lerpPositionAndRotationStep(steps--, toX, toY, toZ, toYaw, toPitch);
            return;
        }
        if (ground != null) {
            fall(level, ground);
            return;
        }
        if (!(getOwner() instanceof Guardian guardian) || target == null || !target.isAlive() || target.level() != level || tickCount > LIFE) {
            fade(level);
            return;
        }
        Vec3 way = aim(target).subtract(position());
        if (tickCount <= delay) {
            setPos(hoverSpot(guardian));
            face(way);
            return;
        }
        if (tickCount == delay + 1) playSound(SoundEvents.TRIDENT_THROW.value(), 0.5F, 1.6F);
        Vec3 motion = getDeltaMovement().lerp(way.normalize().scale(SPEED), tickCount < delay + 20 ? 0.35 : 0.8);
        setDeltaMovement(motion);
        face(motion);
        fly(level, guardian, motion);
    }

    private void fall(ServerLevel level, Vec3 ground) {
        int left = delay - tickCount;
        if (left == FALL) playSound(SoundEvents.TRIDENT_THROW.value(), 0.6F, 0.8F);
        // The origin is the middle of the blade, which is stuck up to it.
        if (left < FALL) setPos(ground.add(0, 1 + (DROP - 1) * Math.max(0, left) / FALL, 0));
        if (left < -STUCK) fade(level);
    }

    /** Hits its target or a monster in the way; bystanders are left alone. */
    private void fly(ServerLevel level, Guardian guardian, Vec3 motion) {
        Vec3 from = position(), to = from.add(motion);
        HitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, this, from, to, getBoundingBox().expandTowards(motion).inflate(0.5),
            entity -> entity instanceof LivingEntity living && living.isAlive() && (living == target || living instanceof Enemy) && guardian.canAttack(living));
        setPos(to);
        if (hit != null) {
            // Blades come close together; without this only the first of them would hurt.
            hit.getEntity().invulnerableTime = 0;
            hit.getEntity().hurt(damageSources().mobProjectile(this, guardian), CompanionConfig.BLADE_DAMAGE.get().floatValue());
            playSound(SoundEvents.AMETHYST_BLOCK_BREAK, 0.8F, 1.3F);
            fade(level);
        } else if (wall.getType() != HitResult.Type.MISS) {
            fade(level);
        }
    }

    private void fade(ServerLevel level) {
        level.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 6, 0.1, 0.1, 0.1, 0.04);
        discard();
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int ignored) {
        toX = x;
        toY = y;
        toZ = z;
        toYaw = yaw;
        toPitch = pitch;
        steps = 2;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation spin = RawAnimation.begin().thenLoop("voar");
        controllers.add(new AnimationController<>(this, "voar", 0, state -> state.setAndContinue(spin)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
