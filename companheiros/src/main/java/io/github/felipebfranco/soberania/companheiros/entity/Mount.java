package io.github.felipebfranco.soberania.companheiros.entity;

import io.github.felipebfranco.soberania.companheiros.CompanionConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.ItemAbilities;
import org.jetbrains.annotations.Nullable;

/**
 * A companion that carries its owner. It takes a saddle, so a click on a bare one still means "sit" and nobody ends up on its
 * back by accident; the saddle also shows who is ready to ride.
 */
public class Mount extends Companion implements PlayerRideableJumping {
    private static final EntityDataAccessor<Boolean> SADDLED = SynchedEntityData.defineId(Mount.class, EntityDataSerializers.BOOLEAN);
    private static final String SADDLED_TAG = "Selado";

    /** Client of the rider only: strength of the jump to make on the next step, 0 to 1. */
    private float pendingJump;

    public Mount(EntityType<? extends Mount> type, Level level, Species species) {
        super(type, level, species);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SADDLED, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(SADDLED_TAG, isSaddled());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(SADDLED, tag.getBoolean(SADDLED_TAG));
    }

    public boolean isSaddled() {
        return entityData.get(SADDLED);
    }

    // ---- saddle and mounting

    @Override
    protected InteractionResult useGear(Player player, InteractionHand hand, ItemStack stack) {
        if (stack.is(Items.SADDLE) && !isSaddled() && !isBaby()) {
            entityData.set(SADDLED, true);
            stack.consume(1, player);
            playSound(SoundEvents.HORSE_SADDLE, 0.5F, 1);
            return InteractionResult.SUCCESS;
        }
        if (isSaddled() && !isVehicle() && stack.canPerformAction(ItemAbilities.SHEARS_REMOVE_ARMOR)) {
            entityData.set(SADDLED, false);
            stack.hurtAndBreak(1, player, getSlotForHand(hand));
            spawnAtLocation(Items.SADDLE);
            playSound(SoundEvents.SHEEP_SHEAR, 1, 1);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    /** With a saddle a click mounts, and sneaking keeps the order to sit. */
    @Override
    protected void ownerClick(Player player) {
        if (!isSaddled() || isBaby() || player.isSecondaryUseActive()) {
            toggleSit();
            return;
        }
        setOrderedToSit(false);
        setInSittingPose(false);
        navigation.stop();
        player.setYRot(getYRot());
        player.startRiding(this);
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        if (isSaddled()) spawnAtLocation(Items.SADDLE);
    }

    // ---- riding

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return isSaddled() && getFirstPassenger() instanceof Player rider && rider.getUUID().equals(getOwnerUUID()) ? rider : super.getControllingPassenger();
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 travel) {
        float forward = rider.zza;
        return new Vec3(rider.xxa * 0.5F, 0, forward > 0 ? forward : forward * 0.3F);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        double effects = getAttributeValue(Attributes.MOVEMENT_SPEED) / species().speed;
        return (float) (species().ride.speed() * effects * CompanionConfig.RIDDEN_SPEED.get());
    }

    @Override
    protected void tickRidden(Player rider, Vec3 travel) {
        super.tickRidden(rider, travel);
        setRot(rider.getYRot(), rider.getXRot() * 0.5F);
        yRotO = yBodyRot = yHeadRot = getYRot();
        if (!isControlledByLocalInstance()) return;
        if (isInWater() && getFluidHeight(FluidTags.WATER) > getFluidJumpThreshold()) {
            // Swims with the head out, like a dog.
            Vec3 motion = getDeltaMovement();
            setDeltaMovement(motion.x, Math.min(0.12, motion.y + 0.05), motion.z);
        } else if (onGround()) {
            if (pendingJump > 0) leap(pendingJump, travel);
            pendingJump = 0;
        }
    }

    private void leap(float strength, Vec3 travel) {
        // The attribute stays as it is for any animal, so the jumps it makes alone are ordinary.
        float up = getJumpPower(strength * species().ride.jump() / (float) getAttributeBaseValue(Attributes.JUMP_STRENGTH));
        Vec3 motion = getDeltaMovement();
        double x = motion.x, z = motion.z;
        if (travel.z > 0) {
            x -= 0.4 * strength * Mth.sin(getYRot() * Mth.DEG_TO_RAD);
            z += 0.4 * strength * Mth.cos(getYRot() * Mth.DEG_TO_RAD);
        }
        setDeltaMovement(x, up, z);
        hasImpulse = true;
        CommonHooks.onLivingJump(this);
    }

    @Override
    public void onPlayerJump(int power) {
        if (canJump()) pendingJump = power >= 90 ? 1 : 0.4F + 0.4F * Math.max(0, power) / 90;
    }

    @Override
    public boolean canJump() {
        return isSaddled() && !isFainted();
    }

    @Override
    public void handleStartJump(int power) {
        playSound(SoundEvents.GOAT_LONG_JUMP, 0.4F, 1);
    }

    @Override
    public void handleStopJump() {}

    /** The rider takes what the mount takes, not the whole fall. */
    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        int damage = calculateFallDamage(distance, multiplier);
        if (damage <= 0) return false;
        hurt(source, damage);
        for (Entity rider : getIndirectPassengers()) rider.hurt(source, damage);
        playBlockFallSound();
        return true;
    }
}
