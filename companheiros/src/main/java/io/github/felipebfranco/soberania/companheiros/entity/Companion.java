package io.github.felipebfranco.soberania.companheiros.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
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

import java.util.UUID;

/** A pet that is tamed, fed, bred, told to sit and followed by, the way the game's wolves and cats are. */
public class Companion extends TamableAnimal implements GeoEntity {
    private static final EntityDataAccessor<Integer> COLLAR = SynchedEntityData.defineId(Companion.class, EntityDataSerializers.INT);
    private static final String COLLAR_TAG = "CorDaColeira";

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("parado");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("andar");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("correr");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("sentado");
    private static final RawAnimation BLINK = RawAnimation.begin().thenLoop("rosto");

    private final Species species;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** Client only: smoothed ground speed in blocks per second, so the feet do not slide. */
    private float pace;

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
            .add(Attributes.ATTACK_DAMAGE, species == Species.OKAMI ? 7 : 2);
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
        if (fleesWhenHurt()) goalSelector.addGoal(2, new TamableAnimalPanicGoal(1.5));
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.25, 8, 2.5F));
        goalSelector.addGoal(6, new BreedGoal(this, 1));
        goalSelector.addGoal(7, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(8, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    protected boolean fleesWhenHurt() {
        return true;
    }

    // ---- data

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(COLLAR, DyeColor.RED.getId());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte(COLLAR_TAG, (byte) collar().getId());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(COLLAR_TAG)) entityData.set(COLLAR, (int) tag.getByte(COLLAR_TAG));
    }

    public DyeColor collar() {
        return DyeColor.byId(entityData.get(COLLAR));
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
        if (level().isClientSide) return owner || isFood(stack) ? InteractionResult.CONSUME : InteractionResult.PASS;
        if (!isTame()) {
            if (!isFood(stack) || !tamedByFood()) return super.mobInteract(player, hand);
            usePlayerItem(player, hand, stack);
            tryToTame(player);
            return InteractionResult.SUCCESS;
        }
        if (isFood(stack) && getHealth() < getMaxHealth()) {
            FoodProperties food = stack.getFoodProperties(this);
            heal(food == null ? 2 : 2 * food.nutrition());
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
        if (!level().isClientSide) setOrderedToSit(false);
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
        super.tick();
        if (level().isClientSide) pace += ((float) Math.hypot(getX() - xo, getZ() - zo) * 20 - pace) * 0.4F;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "corpo", 5, this::pose).setAnimationSpeedHandler(Companion::playback));
        if (species.blinks()) controllers.add(new AnimationController<>(this, "rosto", 0, state -> state.setAndContinue(BLINK)));
    }

    private PlayState pose(AnimationState<Companion> state) {
        if (isInSittingPose() && !isVehicle()) return state.setAndContinue(SIT);
        if (pace < 0.25F) return state.setAndContinue(IDLE);
        return state.setAndContinue(runs() ? RUN : WALK);
    }

    private boolean runs() {
        return pace > species.walkPace * getAgeScale() * 2.4F;
    }

    private double playback() {
        if (isInSittingPose() && !isVehicle() || pace < 0.25F) return 1;
        return Mth.clamp(pace / ((runs() ? species.runPace : species.walkPace) * getAgeScale()), 0.4F, 2.4F);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
