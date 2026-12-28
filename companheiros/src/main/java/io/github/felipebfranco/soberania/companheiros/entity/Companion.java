package io.github.felipebfranco.soberania.companheiros.entity;

import io.github.felipebfranco.soberania.companheiros.CompanionConfig;
import io.github.felipebfranco.soberania.companheiros.compat.TensuraCompat;
import io.github.felipebfranco.soberania.companheiros.fight.PetRules;
import io.github.felipebfranco.soberania.companheiros.wild.Meetings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * A pet that is tamed, fed, bred, told to sit and followed by, the way the game's wolves and cats are. Tamed, it is far stronger, fights
 * for its owner and does not die: it faints and gets up. In the wild it only runs away.
 */
public class Companion extends TamableAnimal implements GeoEntity {
    private static final EntityDataAccessor<Integer> COLLAR = SynchedEntityData.defineId(Companion.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FAINTED = SynchedEntityData.defineId(Companion.class, EntityDataSerializers.BOOLEAN);
    private static final String COLLAR_TAG = "CorDaColeira", STRONG_TAG = "Forte", FAINT_TAG = "Desmaio", RECHARGE_TAG = "RecargaDoGolpe";
    /** How far from the owner it goes after a foe, how close a foe must get to the owner to be seen, and the rest before healing alone. */
    private static final double LEASH = 32, WATCH = 12, NEAR = 7;
    private static final int REST = 200;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("parado");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("andar");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("correr");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("sentado");
    private static final RawAnimation LIE = RawAnimation.begin().thenLoop("desmaiado"), LIE_OKAMI = RawAnimation.begin().thenLoop("deitado");
    private static final RawAnimation BLINK = RawAnimation.begin().thenLoop("rosto");

    private static final boolean TENSURA = ModList.get().isLoaded("tensura");

    private final Species species;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** Client only: smoothed ground speed in blocks per second, so the feet do not slide. */
    private float pace;

    // Server only.
    private double growth;
    /** Ticks since the last blow, given or taken. */
    private int calm;
    private int recharge, faint, bite;
    /** The blow under way: its target, the ticks until the next part of it and which part that is. */
    @Nullable
    private LivingEntity struck;
    private int untilPulse, pulse;
    /** In the wild: whom it came to see and for how long yet. */
    @Nullable
    private Player guest;
    private int welcome;

    public Companion(EntityType<? extends Companion> type, Level level, Species species) {
        super(type, level);
        this.species = species;
        setTame(false, false);
    }

    public static AttributeSupplier.Builder attributes(Species species) {
        AttributeSupplier.Builder builder = Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, species.health)
            .add(Attributes.ARMOR, species.armor)
            .add(Attributes.MOVEMENT_SPEED, species.speed)
            .add(Attributes.ARMOR_TOUGHNESS, 0)
            .add(Attributes.ATTACK_DAMAGE, 2);
        if (species.ride != null) {
            builder.add(Attributes.STEP_HEIGHT, 1.0).add(Attributes.SAFE_FALL_DISTANCE, 6).add(Attributes.FALL_DAMAGE_MULTIPLIER, 0.5);
        }
        return builder;
    }

    public final Species species() {
        return species;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new TamableAnimalPanicGoal(1.5) {
            @Override
            public boolean canUse() {
                return !(isTame() && !isBaby()) && super.canUse();
            }
        });
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.4, true) {
            @Override
            public boolean canUse() {
                return fights() && !isVehicle() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return fights() && !isVehicle() && super.canContinueToUse();
            }
        });
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return fights() && super.canUse();
            }
        });
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.25, 8, 2.5F));
        goalSelector.addGoal(6, new BreedGoal(this, 1));
        goalSelector.addGoal(7, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(8, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(8, new Curious());
        goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    // ---- data

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(COLLAR, DyeColor.RED.getId());
        builder.define(FAINTED, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte(COLLAR_TAG, (byte) collar().getId());
        if (isTame()) tag.putBoolean(STRONG_TAG, true);
        tag.putInt(FAINT_TAG, faint);
        tag.putInt(RECHARGE_TAG, recharge);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(COLLAR_TAG)) entityData.set(COLLAR, (int) tag.getByte(COLLAR_TAG));
        recharge = Math.max(0, tag.getInt(RECHARGE_TAG));
        faint = Math.max(0, tag.getInt(FAINT_TAG));
        entityData.set(FAINTED, faint > 0);
        if (!isTame() || level().isClientSide) return;
        // Who was tamed before they were strong becomes so now, as healthy as it was.
        float health = tag.getBoolean(STRONG_TAG) ? 0 : getHealth() / getMaxHealth();
        strengthen();
        if (health > 0) setHealth(health * getMaxHealth());
    }

    public DyeColor collar() {
        return DyeColor.byId(entityData.get(COLLAR));
    }

    // ---- meeting somebody

    /** For a minute and a half it comes near this player, and calls now and then until they are close. */
    public final void comeTo(Player player) {
        guest = player;
        welcome = 1800;
        // How far it can find a way; the common 16 blocks would leave it standing behind the first hill.
        base(Attributes.FOLLOW_RANGE, 72);
    }

    private void welcome() {
        if (guest == null) return;
        if (--welcome <= 0 || !guest.isAlive() || guest.level() != level() || guest.isSpectator() || distanceToSqr(guest) > 140 * 140) {
            guest = null;
            return;
        }
        if (welcome % 240 == 0 && distanceToSqr(guest) > NEAR * NEAR * 2) Meetings.call(this, guest);
    }

    /** Comes close enough to be seen, not so close as to be in the way. */
    private final class Curious extends Goal {
        private Curious() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return guest != null && !isTame();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (guest == null) return;
            getLookControl().setLookAt(guest, 30, 30);
            if (distanceToSqr(guest) < NEAR * NEAR) navigation.stop();
            else if (tickCount % 20 == 0 || navigation.isDone() && tickCount % 5 == 0) navigation.moveTo(guest, distanceToSqr(guest) > 400 ? 1.6 : 1.1);
        }

        @Override
        public void stop() {
            navigation.stop();
        }
    }

    // ---- strength

    @Override
    protected void applyTamingSideEffects() {
        if (level().isClientSide || !isTame()) return;
        strengthen();
        setHealth(getMaxHealth());
    }

    /** Puts on it what a tamed one of its kind has, from the config, with what it has grown. The attributes are saved with it. */
    private void strengthen() {
        growth = growthNow();
        double all = 1 + growth;
        float before = getMaxHealth();
        base(Attributes.MAX_HEALTH, CompanionConfig.life(species) * all);
        base(Attributes.ATTACK_DAMAGE, CompanionConfig.bite(species) * all);
        base(Attributes.ARMOR, species.might().armor());
        base(Attributes.ARMOR_TOUGHNESS, species.might().toughness());
        base(Attributes.KNOCKBACK_RESISTANCE, species.ride != null || species == Species.OKAMI ? 0.6 : 0.2);
        base(Attributes.FOLLOW_RANGE, 32);
        if (getHealth() > getMaxHealth()) setHealth(getMaxHealth());
        else if (getMaxHealth() > before && isAlive()) setHealth(getHealth() + getMaxHealth() - before);
    }

    private void base(Holder<Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    /** With Tensura, its power grows with what it kills, as with any creature of the pack, and here that makes it stronger. */
    private double growthNow() {
        if (!TENSURA) return 0;
        double birth = species.might().power(), power = TensuraCompat.power(this);
        if (power < birth) TensuraCompat.setPower(this, birth);
        return PetRules.growth(power, birth, CompanionConfig.GROWTH_STEP.get(), CompanionConfig.GROWTH_MOST.get());
    }

    public final double growth() {
        return growth;
    }

    /** What its own blow does, in half hearts. */
    public final float blow() {
        return (float) (CompanionConfig.blow(species) * (1 + growth));
    }

    // ---- fighting

    /** Grown, tamed, on its feet and with no order to sit. */
    public final boolean fights() {
        return isTame() && !isBaby() && !isFainted() && !isOrderedToSit() && isAlive();
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isFainted() && super.canAttack(target) && !(isTame() && Allies.isFriend(getOwnerUUID(), getOwner(), target));
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        return fights() && !Allies.isFriend(getOwnerUUID(), owner, target);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        calm++;
        if (recharge > 0) recharge--;
        if (bite > 0) bite--;
        if (!isTame()) {
            welcome();
            return;
        }
        boolean second = (tickCount + getId()) % 20 == 0;
        if (second) {
            if (calm > REST && getHealth() < getMaxHealth()) heal(getMaxHealth() * CompanionConfig.REGENERATION.get().floatValue());
            if ((tickCount + getId()) % 100 == 0 && TENSURA && Math.abs(growthNow() - growth) > 0.004) strengthen();
        }
        if (struck != null) {
            keepStriking();
            return;
        }
        if (!fights()) return;
        LivingEntity target = getTarget();
        if (second) {
            LivingEntity owner = getOwner();
            if (target != null && (!target.isAlive() || !canAttack(target) || owner != null && owner.level() == level() && distanceToSqr(owner) > LEASH * LEASH)) {
                setTarget(null);
                navigation.stop();
                target = null;
            }
            if (target == null) watchOwner(owner);
        }
        if (target == null) return;
        calm = 0;
        if (strikes(target)) return;
        // The one that carries somebody goes where it is taken; it bites whoever is within reach.
        if (isVehicle() && bite == 0 && isWithinMeleeAttackRange(target) && hasLineOfSight(target)) {
            bite = 20;
            doHurtTarget(target);
        }
    }

    /** Once a second, goes for whoever is after the owner, before the first blow. */
    private void watchOwner(@Nullable LivingEntity owner) {
        if (owner == null || distanceToSqr(owner) > 256) return;
        level().getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(WATCH, 6, WATCH), mob -> mob.getTarget() == owner && canAttack(mob)).stream()
            .min(Comparator.comparingDouble(owner::distanceToSqr)).ifPresent(this::setTarget);
    }

    /** Begins its own blow if it is time to. */
    protected boolean strikes(LivingEntity target) {
        Strike strike = Strike.of(species);
        return strike != null && recharge == 0 && distanceToSqr(target) < strike.reach * strike.reach && hasLineOfSight(target) && strike(target);
    }

    /** Begins its own blow, recharged or not. False if it has none or is in the middle of one. */
    public boolean strike(LivingEntity target) {
        Strike strike = Strike.of(species);
        if (strike == null || struck != null) return false;
        recharge = strike.recharge * 20;
        struck = target;
        untilPulse = strike.windup;
        pulse = 0;
        if (!isVehicle()) {
            navigation.stop();
            lookAt(target, 360, 90);
            yBodyRot = yHeadRot = getYRot();
        }
        triggerAnim("acao", "especial");
        return true;
    }

    private void keepStriking() {
        Strike strike = Strike.of(species);
        if (strike == null || struck == null || !struck.isAlive() || struck.level() != level() || !isAlive() || !canAttack(struck)) {
            struck = null;
            return;
        }
        calm = 0;
        if (!isVehicle()) {
            navigation.stop();
            getLookControl().setLookAt(struck, 60, 60);
        }
        if (--untilPulse > 0) return;
        if (pulse == 0 || strike.pulses < 5 || pulse % 3 == 0) strike.sound(this);
        strike.land(this, struck, pulse);
        untilPulse = strike.gap;
        if (++pulse >= strike.pulses) struck = null;
    }

    /** The chosen one and the enemies near a place; bystanders are left alone. */
    final List<LivingEntity> foesAround(Vec3 middle, double radius, LivingEntity chosen) {
        LivingEntity owner = getOwner();
        return new ArrayList<>(level().getEntitiesOfClass(LivingEntity.class, new AABB(middle, middle).inflate(radius + 1, radius, radius + 1), each -> each.isAlive()
            && each.getBoundingBox().distanceToSqr(middle) <= radius * radius && canAttack(each)
            && (each == chosen || each instanceof Enemy || each instanceof Mob mob && mob.getTarget() != null && (mob.getTarget() == owner || mob.getTarget() == this))));
    }

    final Vec3 mouth() {
        Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot).scale(getBbWidth() * 0.8);
        return new Vec3(getX() + ahead.x, getEyeY() - 0.1, getZ() + ahead.z);
    }

    public final int recharge() {
        return recharge;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        triggerAnim("acao", "ataque");
        calm = 0;
        return super.doHurtTarget(target);
    }

    // ---- fainting

    public final boolean isFainted() {
        return entityData.get(FAINTED);
    }

    /** Seconds until it gets up. */
    public final int faintSeconds() {
        return (faint + 19) / 20;
    }

    /** Tamed, it falls instead of dying, unless what kills it is the void, a command or the owner on purpose. */
    @Override
    public void die(DamageSource cause) {
        if (level().isClientSide || !isTame() || CompanionConfig.FAINT.get() == 0 || cause.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || cause.getEntity() != null && cause.getEntity() == getOwner()) {
            super.die(cause);
            return;
        }
        faint();
    }

    public final void faint() {
        faint = CompanionConfig.FAINT.get() * 20;
        entityData.set(FAINTED, true);
        setHealth(1);
        removeAllEffects();
        clearFire();
        ejectPassengers();
        struck = null;
        setTarget(null);
        navigation.stop();
        // Nobody keeps beating who is down.
        level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(24), mob -> mob.getTarget() == this).forEach(mob -> mob.setTarget(null));
        playSound(getDeathSound(), 1, 0.8F);
        if (getOwner() instanceof ServerPlayer owner) {
            owner.displayClientMessage(Component.translatable("mensagem.soberania_companheiros.desmaiou", getDisplayName(), CompanionConfig.FAINT.get()), true);
        }
    }

    private void lieDown() {
        if (tickCount % 20 == 0 && level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + getBbHeight() * 0.5, getZ(), 3, 0.3, 0.1, 0.3, 0.01);
        if (--faint > 0) return;
        entityData.set(FAINTED, false);
        setHealth(getMaxHealth() * 0.4F);
        calm = REST;
        level().broadcastEntityEvent(this, (byte) 7);
    }

    /** Down, it is out of the fight for everybody. */
    @Override
    public boolean canBeSeenAsEnemy() {
        return !isFainted() && super.canBeSeenAsEnemy();
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isFainted();
    }

    // ---- taming, feeding and orders

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(species.voice.food);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean owner = isTame() && isOwnedBy(player);
        if (isFainted()) return InteractionResult.PASS;
        if (level().isClientSide) return owner || isFood(stack) ? InteractionResult.CONSUME : InteractionResult.PASS;
        if (!isTame()) {
            if (!isFood(stack) || !tamedByFood()) return super.mobInteract(player, hand);
            usePlayerItem(player, hand, stack);
            tryToTame(player);
            return InteractionResult.SUCCESS;
        }
        if (isFood(stack) && getHealth() < getMaxHealth()) {
            FoodProperties food = stack.getFoodProperties(this);
            heal(PetRules.meal(food == null ? 1 : food.nutrition(), getMaxHealth()));
            usePlayerItem(player, hand, stack);
            gameEvent(GameEvent.EAT);
            return InteractionResult.SUCCESS;
        }
        if (owner) {
            if (stack.getItem() instanceof DyeItem dye && dye.getDyeColor() != collar()) {
                entityData.set(COLLAR, dye.getDyeColor().getId());
                stack.consume(1, player);
                return InteractionResult.SUCCESS;
            }
            InteractionResult gear = useGear(player, hand, stack);
            if (gear.consumesAction()) return gear;
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (result.consumesAction() || !owner || hand != InteractionHand.MAIN_HAND) return result;
        ownerClick(player);
        return InteractionResult.SUCCESS_NO_ITEM_USED;
    }

    /** False for who is won in some other way. */
    protected boolean tamedByFood() {
        return true;
    }

    /** The owner used an item on it that the subclass may care about. */
    protected InteractionResult useGear(Player player, InteractionHand hand, ItemStack stack) {
        return InteractionResult.PASS;
    }

    /** The owner clicked and nothing else happened. */
    protected void ownerClick(Player player) {
        toggleSit();
    }

    protected final void toggleSit() {
        setOrderedToSit(!isOrderedToSit());
        jumping = false;
        navigation.stop();
        setTarget(null);
    }

    private void tryToTame(Player player) {
        if (random.nextInt(species.tameOneIn) == 0 && !EventHooks.onAnimalTame(this, player)) {
            tame(player);
            navigation.stop();
            setTarget(null);
            setOrderedToSit(true);
            level().broadcastEntityEvent(this, (byte) 7);
        } else {
            level().broadcastEntityEvent(this, (byte) 6);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) return false;
        if (!level().isClientSide && isTame()) {
            boolean sure = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
            if (isFainted() && !sure) return false;
            // A stray blow of the owner's side does nothing; the owner has to crouch to mean it.
            if (!sure && getOwnerUUID() != null && Allies.isFrom(getOwnerUUID(), source.getEntity())
                && !(source.getDirectEntity() == getOwner() && getOwner() != null && getOwner().isShiftKeyDown())) return false;
        }
        if (!level().isClientSide) setOrderedToSit(false);
        guest = null;
        calm = 0;
        return super.hurt(source, amount);
    }

    // ---- young

    /** Several species share a class, so the type is what counts. */
    @Override
    public boolean canMate(Animal other) {
        return other != this && other.getType() == getType() && other instanceof Companion mate
            && isTame() && mate.isTame() && !mate.isInSittingPose() && isInLove() && mate.isInLove();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        if (!(getType().create(level) instanceof Companion young)) return null;
        UUID owner = getOwnerUUID();
        if (owner != null) {
            young.setOwnerUUID(owner);
            young.setTame(true, true);
            Companion like = random.nextBoolean() || !(other instanceof Companion mate) ? this : mate;
            young.entityData.set(COLLAR, like.entityData.get(COLLAR));
        }
        return young;
    }

    // ---- sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isTame() && random.nextInt(3) == 0 ? species.voice.tame : species.voice.wild;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return species.voice.hurt;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return species.voice.death;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOLF_STEP, 0.15F, species.pitch);
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * species.pitch;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    // ---- animation

    /** Tails and flames reach far out of the body. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1.5);
    }

    @Override
    public void tick() {
        // Mods that take life away directly do not go through the blow.
        if (!level().isClientSide && getHealth() <= 0 && !dead && isTame() && CompanionConfig.FAINT.get() > 0) faint();
        super.tick();
        if (!level().isClientSide && isFainted()) lieDown();
        if (level().isClientSide) pace += ((float) Math.hypot(getX() - xo, getZ() - zo) * 20 - pace) * 0.4F;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "corpo", 5, this::pose).setAnimationSpeedHandler(Companion::playback));
        controllers.add(new AnimationController<>(this, "acao", 3, state -> PlayState.STOP)
            .triggerableAnim("ataque", RawAnimation.begin().thenPlay("ataque"))
            .triggerableAnim("especial", RawAnimation.begin().thenPlay("especial")));
        if (species.blinks()) controllers.add(new AnimationController<>(this, "rosto", 0, state -> state.setAndContinue(BLINK)));
    }

    private PlayState pose(AnimationState<Companion> state) {
        if (isFainted()) return state.setAndContinue(species == Species.OKAMI ? LIE_OKAMI : LIE);
        if (isInSittingPose() && !isVehicle()) return state.setAndContinue(SIT);
        if (pace < 0.25F) return state.setAndContinue(IDLE);
        return state.setAndContinue(runs() ? RUN : WALK);
    }

    private boolean runs() {
        return pace > species.walkPace * getAgeScale() * 2.4F;
    }

    private double playback() {
        if (isFainted() || isInSittingPose() && !isVehicle() || pace < 0.25F) return 1;
        return Mth.clamp(pace / ((runs() ? species.runPace : species.walkPace) * getAgeScale()), 0.4F, 2.4F);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
