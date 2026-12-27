package io.github.felipebfranco.soberania.companheiros.entity;

import io.github.felipebfranco.soberania.companheiros.CompanionConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Comparator;

/** The wolf with the sun disc: throws swords of light at the owner's enemies and shields the owner. */
public class Guardian extends Companion {
    private static final String BLADES_TAG = "RecargaDasEspadas", SHIELD_TAG = "RecargaDoEscudo";
    private static final double REACH = 16;
    /** Middle of the disc above the feet, in blocks. */
    static final double DISC = 2;

    private int bladeCooldown, shieldCooldown;

    public Guardian(EntityType<? extends Guardian> type, Level level, Species species) {
        super(type, level, species);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.3, true));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
    }

    /** Only the sun ember wins it: see SunPact. */
    @Override
    protected boolean tamedByFood() {
        return false;
    }

    // One for each victory: it never breeds, whatever asks for it. Food only heals it.

    @Override
    public boolean canFallInLove() {
        return false;
    }

    @Override
    public void setInLove(@Nullable Player player) {}

    @Override
    public void setInLoveTime(int time) {}

    @Override
    public boolean isInLove() {
        return false;
    }

    @Override
    public boolean canMate(Animal other) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {}

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    protected boolean fleesWhenHurt() {
        return false;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return super.canAttack(target) && !Allies.isFriend(getOwnerUUID(), getOwner(), target);
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        return !Allies.isFriend(getOwnerUUID(), owner, target);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        // The one way left in is the saved data.
        resetLove();
        if (bladeCooldown > 0) bladeCooldown--;
        if (shieldCooldown > 0) shieldCooldown--;
        if (isOrderedToSit()) return;
        LivingEntity target = getTarget();
        if (target == null) {
            if ((tickCount + getId()) % 20 == 0) watchOwner();
        } else if (bladeCooldown == 0 && distanceToSqr(target) < REACH * REACH && hasLineOfSight(target)) {
            throwBlades(target);
        }
    }

    /** Once a second, goes for whoever is after the owner, before the first blow. */
    private void watchOwner() {
        LivingEntity owner = getOwner();
        if (owner == null || distanceToSqr(owner) > REACH * REACH) return;
        level().getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(12, 6, 12), mob -> mob.getTarget() == owner && canAttack(mob)).stream()
            .min(Comparator.comparingDouble(owner::distanceToSqr)).ifPresent(this::setTarget);
    }

    /** The nearest monster around, for the admin command. */
    @Nullable
    public LivingEntity nearestEnemy() {
        return level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(REACH), mob -> mob instanceof Enemy && canAttack(mob)).stream()
            .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** Raises a fan of blades out of the disc; each one leaves a little after the other. Returns how many. */
    public int throwBlades(LivingEntity target) {
        bladeCooldown = CompanionConfig.BLADE_COOLDOWN.get() * 20;
        int count = CompanionConfig.BLADES.get();
        for (int i = 0; i < count; i++) {
            level().addFreshEntity(new LightBlade(this, target, count == 1 ? 0 : 2F * i / (count - 1) - 1, 10 + 4 * i));
        }
        triggerAnim("acao", "ataque");
        triggerAnim("disco", "dispara");
        playSound(SoundEvents.ILLUSIONER_CAST_SPELL, 0.8F, 1.4F);
        return count;
    }

    /** Close enough, awake to the danger and recharged. */
    public boolean canShield() {
        return shieldCooldown == 0 && !isOrderedToSit() && isAlive() && CompanionConfig.SHIELD_POOL.get() > 0;
    }

    /** Null if the shield is turned off in the config. */
    @Nullable
    public LightShield raiseShield(LivingEntity who) {
        if (CompanionConfig.SHIELD_POOL.get() <= 0) return null;
        shieldCooldown = CompanionConfig.SHIELD_COOLDOWN.get() * 20;
        LightShield old = LightShield.of(who);
        if (old != null) old.discard();
        LightShield shield = new LightShield(who);
        level().addFreshEntity(shield);
        triggerAnim("disco", "dispara");
        shield.playSound(SoundEvents.BEACON_ACTIVATE, 0.8F, 1.7F);
        return shield;
    }

    public int bladeCooldown() {
        return bladeCooldown;
    }

    public int shieldCooldown() {
        return shieldCooldown;
    }

    Vec3 disc() {
        return position().add(0, DISC * getAgeScale(), 0);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        triggerAnim("acao", "ataque");
        return super.doHurtTarget(target);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(BLADES_TAG, bladeCooldown);
        tag.putInt(SHIELD_TAG, shieldCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        bladeCooldown = Math.max(0, tag.getInt(BLADES_TAG));
        shieldCooldown = Math.max(0, tag.getInt(SHIELD_TAG));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        RawAnimation turning = RawAnimation.begin().thenLoop("disco");
        controllers.add(new AnimationController<>(this, "disco", 4, state -> state.setAndContinue(turning))
            .triggerableAnim("dispara", RawAnimation.begin().thenPlay("disco_dispara")));
        controllers.add(new AnimationController<>(this, "acao", 2, state -> PlayState.STOP)
            .triggerableAnim("ataque", RawAnimation.begin().thenPlay("ataque")));
    }
}
