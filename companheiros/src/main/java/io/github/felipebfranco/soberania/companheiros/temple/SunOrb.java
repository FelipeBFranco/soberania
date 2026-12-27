package io.github.felipebfranco.soberania.companheiros.temple;

import io.github.felipebfranco.soberania.companheiros.CompanionContent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Experience that belongs to one fighter and flies only to them. It is not one of the game's orbs on purpose: those go to whoever is
 * near, and other mods join them, pull them and keep them. The altar only crosses out the debt when it arrives, so one that gets lost
 * is made again.
 */
public class SunOrb extends Entity {
    private static final int BURST = 12, LATE = 200;
    private static final EntityDataAccessor<Integer> VALUE = SynchedEntityData.defineId(SunOrb.class, EntityDataSerializers.INT);

    @Nullable
    private SunAltarEntity altar;
    @Nullable
    private UUID fighter;

    public SunOrb(EntityType<? extends SunOrb> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    SunOrb(SunAltarEntity altar, UUID fighter, int value, Vec3 from) {
        this(CompanionContent.ORB.get(), altar.getLevel());
        this.altar = altar;
        this.fighter = fighter;
        entityData.set(VALUE, value);
        setPos(from);
        setDeltaMovement(random.nextGaussian() * 0.16, 0.22 + random.nextDouble() * 0.2, random.nextGaussian() * 0.16);
    }

    public int value() {
        return entityData.get(VALUE);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level && !steer(level)) {
            discard();
            return;
        }
        setPos(position().add(getDeltaMovement()));
    }

    /** False when it is over: it arrived, or there is nobody to go to. */
    private boolean steer(ServerLevel level) {
        if (altar == null || altar.isRemoved() || fighter == null || !(level.getPlayerByUUID(fighter) instanceof ServerPlayer player) || !player.isAlive()) return false;
        Vec3 way = player.position().add(0, player.getBbHeight() / 2, 0).subtract(position());
        if (way.lengthSqr() > 64 * 64) return false;
        if (tickCount > LATE || tickCount > BURST && way.lengthSqr() < 1.4 * 1.4) {
            altar.paid(fighter, value());
            player.giveExperiencePoints(value());
            level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.15F, 0.6F + random.nextFloat() * 0.8F);
            return false;
        }
        double speed = Math.min(1.2, 0.2 + 0.03 * Math.max(0, tickCount - BURST));
        setDeltaMovement(tickCount <= BURST ? getDeltaMovement().scale(0.92) : getDeltaMovement().lerp(way.normalize().scale(Math.min(speed, way.length())), 0.35));
        hasImpulse = true;
        return true;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && !isRemoved() && altar != null && fighter != null) altar.landed(fighter, value());
        super.remove(reason);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(VALUE, 1);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
