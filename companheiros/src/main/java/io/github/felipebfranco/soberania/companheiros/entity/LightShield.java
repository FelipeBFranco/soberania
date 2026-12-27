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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Hoops of light and fire around somebody. Being an entity, everybody near sees it with no packet of our own. Never saved. */
public class LightShield extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> PROTECTED = SynchedEntityData.defineId(LightShield.class, EntityDataSerializers.INT);
    /** Server thread only: the open shield of each protected body. */
    private static final Map<UUID, LightShield> OPEN = new HashMap<>();

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private LivingEntity body;
    private float pool;
    private int left;

    public LightShield(EntityType<? extends LightShield> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    LightShield(LivingEntity body) {
        this(CompanionContent.SHIELD.get(), body.level());
        this.body = body;
        pool = CompanionConfig.SHIELD_POOL.get().floatValue();
        left = CompanionConfig.SHIELD_SECONDS.get() * 20;
        entityData.set(PROTECTED, body.getId());
        setPos(body.position());
        OPEN.put(body.getUUID(), this);
    }

    /** Only the drawing, around a boss that keeps the count itself. */
    static LightShield show(SunBoss boss) {
        LightShield shield = new LightShield(CompanionContent.SHIELD.get(), boss.level());
        shield.body = boss;
        shield.left = Integer.MAX_VALUE;
        shield.entityData.set(PROTECTED, boss.getId());
        shield.setPos(boss.position());
        return shield;
    }

    @Nullable
    public static LightShield of(LivingEntity body) {
        return OPEN.get(body.getUUID());
    }

    public static void forgetAll() {
        OPEN.clear();
    }

    /** Takes the blow and returns what gets through. */
    public float absorb(float damage) {
        float taken = Math.min(damage, pool);
        pool -= taken;
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1, getZ(), 8, 0.6, 0.6, 0.6, 0.05);
            playSound(pool > 0 ? SoundEvents.AMETHYST_BLOCK_HIT : SoundEvents.GLASS_BREAK, 1, 1.2F);
        }
        if (pool <= 0) discard();
        return damage - taken;
    }

    public float pool() {
        return pool;
    }

    /** Whoever it surrounds, on either side; null if not loaded here. */
    @Nullable
    public Entity protectedBody() {
        return level().getEntity(entityData.get(PROTECTED));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (body == null || !body.isAlive() || body.level() != level() || --left <= 0) {
            discard();
            return;
        }
        setPos(body.position());
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && body != null) OPEN.remove(body.getUUID(), this);
        super.remove(reason);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PROTECTED, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation spin = RawAnimation.begin().thenLoop("girar");
        controllers.add(new AnimationController<>(this, "girar", 0, state -> state.setAndContinue(spin)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
