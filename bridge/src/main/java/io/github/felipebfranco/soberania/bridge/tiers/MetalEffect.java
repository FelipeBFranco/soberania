package io.github.felipebfranco.soberania.bridge.tiers;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What a power of the kingdom's metals leaves in the world for a moment. It touches no block and is never saved. */
public final class MetalEffect extends Entity {
    public enum Kind {
        /** Crystals out of the ground that hold somebody. */
        CRYSTALS,
        /** Light in the shape of a blow, that flies straight ahead. */
        SLASH,
        /** The sword of light that falls from the sky. */
        JUDGEMENT;

        private static final Kind[] ALL = values();
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(MetalEffect.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(MetalEffect.class, EntityDataSerializers.INT);
    /** As wide as the one it is for, in blocks. */
    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(MetalEffect.class, EntityDataSerializers.FLOAT);

    private static final ResourceLocation HELD = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "cristais");
    private static final List<Holder<Attribute>> STILL = List.of(Attributes.MOVEMENT_SPEED, Attributes.FLYING_SPEED, Attributes.JUMP_STRENGTH);

    /** Blocks the slash flies in a tick. */
    private static final double FLIGHT = 1.6;
    /** Ticks the sword takes to fall, and all it stays. */
    public static final int FALL = 10;
    private static final int JUDGEMENT_LIFE = 34;

    @Nullable private LivingEntity held;
    @Nullable private ServerPlayer owner;
    private float damage;
    /** Whom the slash has already cut. */
    private final Set<LivingEntity> cut = new HashSet<>();

    public MetalEffect(EntityType<? extends MetalEffect> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    private static MetalEffect of(Kind kind, Level level, int life, float width) {
        MetalEffect effect = new MetalEffect(TierContent.EFFECT.get(), level);
        effect.entityData.set(KIND, kind.ordinal());
        effect.entityData.set(LIFE, life);
        effect.entityData.set(WIDTH, width);
        return effect;
    }

    /** Holds the target where it is. */
    static void hold(LivingEntity target, int ticks) {
        MetalEffect crystals = of(Kind.CRYSTALS, target.level(), ticks, target.getBbWidth());
        crystals.held = target;
        crystals.setPos(target.position());
        crystals.setYRot(target.getRandom().nextFloat() * 360);
        for (Holder<Attribute> attribute : STILL) {
            AttributeInstance instance = target.getAttribute(attribute);
            if (instance != null) instance.addOrUpdateTransientModifier(new AttributeModifier(HELD, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
        target.hurtMarked = true;
        target.level().addFreshEntity(crystals);
    }

    static boolean isHeld(LivingEntity body) {
        AttributeInstance speed = body.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(HELD);
    }

    static void slash(ServerPlayer player) {
        int range = BridgeConfig.TOOLS.slashRange.get();
        MetalEffect slash = of(Kind.SLASH, player.level(), (int) Math.ceil(range / FLIGHT), 3);
        slash.owner = player;
        slash.damage = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * BridgeConfig.TOOLS.slashDamage.get());
        slash.setPos(player.getEyePosition().add(0, -0.35, 0));
        slash.setRot(player.getYRot(), player.getXRot());
        player.level().addFreshEntity(slash);
    }

    static void judge(ServerPlayer player, LivingEntity target) {
        MetalEffect sword = of(Kind.JUDGEMENT, player.level(), JUDGEMENT_LIFE, 1);
        sword.owner = player;
        sword.damage = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * BridgeConfig.TOOLS.judgementDamage.get());
        sword.setPos(target.position());
        sword.setYRot(player.getYRot());
        player.level().addFreshEntity(sword);
        player.level().playSound(null, target.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5F, 1.6F);
    }

    public Kind kind() {
        return Kind.ALL[Math.clamp(entityData.get(KIND), 0, Kind.ALL.length - 1)];
    }

    public int life() {
        return entityData.get(LIFE);
    }

    public float width() {
        return entityData.get(WIDTH);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = position();
        // The screen moves it by itself, along the same line.
        if (kind() == Kind.SLASH) setPos(from.add(getLookAngle().scale(FLIGHT)));
        if (level().isClientSide) return;
        // Whoever left or changed worlds strikes nobody.
        if (owner != null && (owner.isRemoved() || owner.level() != level())) discard();
        else if (kind() == Kind.SLASH) fly(from);
        else if (kind() == Kind.JUDGEMENT && tickCount == FALL) fall();
        if (isRemoved()) return;
        if (tickCount >= life() || held != null && !held.isAlive()) discard();
    }

    private void fly(Vec3 from) {
        BlockHitResult wall = level().clip(new ClipContext(from, position(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) setPos(wall.getLocation());
        for (LivingEntity foe : Sides.foesAround(owner, new AABB(from, position()).inflate(1.3, 0.7, 1.3))) {
            if (foe.hasLineOfSight(this) && cut.add(foe)) ArmorPowers.strike(owner, foe, damageSources().playerAttack(owner), damage);
        }
        if (wall.getType() != HitResult.Type.MISS) discard();
    }

    private void fall() {
        double radius = BridgeConfig.TOOLS.judgementRadius.get();
        for (LivingEntity foe : Sides.foesAround(owner, getBoundingBox().inflate(radius, 3, radius))) {
            if (foe.position().subtract(position()).horizontalDistance() <= radius + foe.getBbWidth() / 2) ArmorPowers.strike(owner, foe, damageSources().playerAttack(owner), damage);
        }
        ServerLevel level = (ServerLevel) level();
        level.playSound(null, blockPosition(), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1.5F, 0.8F);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.2, getZ(), 40, radius * 0.4, 0.1, radius * 0.4, 0.08);
        level.sendParticles(ParticleTypes.FLASH, getX(), getY() + 1, getZ(), 1, 0, 0, 0, 0);
    }

    /** However it ends, whoever it held is let go. */
    @Override
    public void remove(RemovalReason reason) {
        if (held != null) {
            // Two of them may hold the same one: only the last to end lets it go.
            boolean another = !level().getEntitiesOfClass(MetalEffect.class, getBoundingBox().inflate(8), other -> other != this && other.held == held && !other.isRemoved()).isEmpty();
            if (!another) {
                for (Holder<Attribute> attribute : STILL) {
                    AttributeInstance instance = held.getAttribute(attribute);
                    if (instance != null) instance.removeModifier(HELD);
                }
            }
            held = null;
        }
        super.remove(reason);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0).define(LIFE, 20).define(WIDTH, 1F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public AABB getBoundingBoxForCulling() {
        return kind() == Kind.JUDGEMENT ? getBoundingBox().inflate(4).expandTowards(0, 24, 0) : getBoundingBox().inflate(3 + width());
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }
}
