package io.github.felipebfranco.soberania.companheiros.entity;

import io.github.felipebfranco.soberania.companheiros.CompanionConfig;
import io.github.felipebfranco.soberania.companheiros.CompanionContent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/** A drawing of light on the floor: shows where a blow of the Okami will land and, for circles and waves, lands it. */
public class SunMark extends Entity {
    public enum Kind {
        /** Fills up and bursts. */
        CIRCLE,
        /** The path of a charge; only a warning. */
        LANE,
        /** Grows from the middle; whoever jumps lets it pass. */
        WAVE,
        /** Safe from the sun. */
        SHELTER,
        /** The whole arena before the sun; only a warning. */
        BLAZE
    }

    /** Blocks per tick. */
    public static final float WAVE_SPEED = 0.6F;
    private static final double WAVE_HEIGHT = 0.9;
    /** How far up and down a circle in the air reaches. */
    private static final double AIR = 3;

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(SunMark.class, EntityDataSerializers.INT);
    /** Radius, or length of a lane. */
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(SunMark.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DELAY = SynchedEntityData.defineId(SunMark.class, EntityDataSerializers.INT);

    /** Blocks a tick, east and south: some circles slide, on both sides alike. */
    private static final EntityDataAccessor<Float> DRIFT_X = SynchedEntityData.defineId(SunMark.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DRIFT_Z = SynchedEntityData.defineId(SunMark.class, EntityDataSerializers.FLOAT);

    @Nullable
    private SunBoss boss;
    @Nullable
    private CompanionConfig.Blow blow;
    private final Set<Integer> struck = new HashSet<>();
    private boolean inAir;

    public SunMark(EntityType<? extends SunMark> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    private SunMark(SunBoss boss, Kind kind, Vec3 where, float size, int delay, @Nullable CompanionConfig.Blow blow) {
        this(CompanionContent.MARK.get(), boss.level());
        this.boss = boss;
        this.blow = blow;
        entityData.set(KIND, kind.ordinal());
        entityData.set(SIZE, size);
        entityData.set(DELAY, delay);
        setPos(where);
        setOldPosAndRot();
    }

    static SunMark circle(SunBoss boss, Vec3 where, float radius, int delay, CompanionConfig.Blow blow) {
        return new SunMark(boss, Kind.CIRCLE, where, radius, delay, blow);
    }

    /** Around somebody who flies: it also reaches below. */
    static SunMark airCircle(SunBoss boss, Vec3 where, float radius, int delay, CompanionConfig.Blow blow) {
        SunMark mark = circle(boss, where, radius, delay, blow);
        mark.inAir = true;
        return mark;
    }

    static SunMark lane(SunBoss boss, Vec3 from, Vec3 way, float length, double speed, int delay) {
        SunMark mark = new SunMark(boss, Kind.LANE, from, length, delay + (int) (length / speed), null);
        mark.setYRot((float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG));
        mark.setOldPosAndRot();
        return mark;
    }

    static SunMark wave(SunBoss boss, Vec3 middle, float radius) {
        return new SunMark(boss, Kind.WAVE, middle, radius, (int) (radius / WAVE_SPEED), CompanionConfig.Blow.WAVE);
    }

    static SunMark shelter(SunBoss boss, Vec3 where, float radius, int delay, Vec3 drift) {
        SunMark mark = new SunMark(boss, Kind.SHELTER, where, radius, delay + 8, null);
        mark.entityData.set(DRIFT_X, (float) drift.x);
        mark.entityData.set(DRIFT_Z, (float) drift.z);
        return mark;
    }

    static SunMark blaze(SunBoss boss, Vec3 middle, float radius, int delay) {
        return new SunMark(boss, Kind.BLAZE, middle, radius, delay, null);
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public int delay() {
        return Math.max(1, entityData.get(DELAY));
    }

    /** Whether this body stands in it. */
    boolean holds(Entity body) {
        return distance(body) < size() + 0.2;
    }

    boolean isFrom(SunBoss boss) {
        return this.boss == boss;
    }

    @Override
    public void tick() {
        super.tick();
        float east = entityData.get(DRIFT_X), south = entityData.get(DRIFT_Z);
        if (east != 0 || south != 0) setPos(getX() + east, getY(), getZ() + south);
        if (!(level() instanceof ServerLevel level)) return;
        if (boss == null || boss.isRemoved()) {
            discard();
            return;
        }
        if (kind() == Kind.WAVE) roll(level);
        if (tickCount < delay()) return;
        if (kind() == Kind.CIRCLE) burst(level);
        discard();
    }

    private void burst(ServerLevel level) {
        float radius = size();
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.3, getZ(), (int) (20 * radius), radius / 2, 0.3, radius / 2, 0.08);
        playSound(SoundEvents.FIRECHARGE_USE, 1.2F, 0.8F);
        for (LivingEntity victim : boss.victims(level, new AABB(position(), position()).inflate(radius + 1, 0, radius + 1).expandTowards(0, inAir ? AIR : 4, 0).expandTowards(0, inAir ? -AIR : -1.5, 0))) {
            if (distance(victim) <= radius + victim.getBbWidth() / 2) boss.strike(victim, blow, 0.5);
        }
    }

    private void roll(ServerLevel level) {
        float radius = tickCount * WAVE_SPEED;
        for (LivingEntity victim : boss.victims(level, new AABB(position(), position()).inflate(radius + 2, 0, radius + 2).expandTowards(0, WAVE_HEIGHT, 0).expandTowards(0, -1.5, 0))) {
            if (Math.abs(distance(victim) - radius) < 0.8 && victim.getY() < getY() + WAVE_HEIGHT && struck.add(victim.getId())) boss.strike(victim, blow, 0.4);
        }
    }

    private double distance(Entity other) {
        return other.position().subtract(position()).horizontalDistance();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(size() + 1, 2, size() + 1);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(SIZE, 1F);
        builder.define(DELAY, 20);
        builder.define(DRIFT_X, 0F);
        builder.define(DRIFT_Z, 0F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
