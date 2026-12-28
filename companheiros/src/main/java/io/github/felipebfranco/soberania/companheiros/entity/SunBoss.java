package io.github.felipebfranco.soberania.companheiros.entity;

import io.github.felipebfranco.soberania.companheiros.CompanionConfig;
import io.github.felipebfranco.soberania.companheiros.CompanionContent;
import io.github.felipebfranco.soberania.companheiros.fight.DamageGate;
import io.github.felipebfranco.soberania.companheiros.fight.SunMove;
import io.github.felipebfranco.soberania.companheiros.fight.SunRules;
import io.github.felipebfranco.soberania.companheiros.temple.SunAltarEntity;
import io.github.felipebfranco.soberania.companheiros.temple.SunPact;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Okami of the temple: sleeps by its altar, fights in four phases and, once beaten, lies down in peace. It belongs to the altar,
 * which remembers everything and makes it again when it is missing, so it is never saved itself.
 */
public class SunBoss extends PathfinderMob implements GeoEntity, Enemy {
    public enum Mode { SLEEPING, FIGHTING, SERENE }

    /** Size against the drawing; the companion's is in {@link Species}. */
    private static final float SCALE = 2.5F;
    private static final EntityDimensions AS_COMPANION = EntityDimensions.scalable(1.2F, 1.2F);
    /** Blocks from its middle, which is about three behind the muzzle: where it prowls, where it feels crowded and how near the altar. */
    private static final double PROWL = 8.5, CLOSE = 6, ALTAR_SIDE = 3.5;
    /** Ticks in the arena that count as having fought, for who only heals or commands. */
    private static final int PRESENCE = 600;
    /** Ticks off the ground from which the swords go after somebody, and height that counts as flying. */
    private static final int ALOFT = 30;
    private static final double FLYING = 2.5;
    /** Ticks of walking, pouncing and charging without leaving a spot from which it takes itself for stuck. */
    private static final int STUCK = 80;
    /** An attribute of Tensura: with it, common resistances do not annul its blows, and the ones that nullify still work on the bodily ones. */
    private static final ResourceLocation OVERPOWERS = ResourceLocation.fromNamespaceAndPath("tensura", "resistance_degradation");

    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(SunBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(SunBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(SunBoss.class, EntityDataSerializers.INT);
    /** How fast the clips of the move play, so that the body strikes when the warning ends. */
    private static final EntityDataAccessor<Float> TEMPO = SynchedEntityData.defineId(SunBoss.class, EntityDataSerializers.FLOAT);

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("parado");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("andar");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("correr");
    private static final RawAnimation ASLEEP = RawAnimation.begin().thenLoop("dormindo");
    private static final RawAnimation CALM = RawAnimation.begin().thenLoop("deitado");
    private static final RawAnimation DIZZY = RawAnimation.begin().thenLoop("atordoado");
    private static final RawAnimation DISC = RawAnimation.begin().thenLoop("disco");
    /** The jump of the bite, the same as the companion's attack. */
    private static final String POUNCE = "ataque";
    private static final RawAnimation SUN = RawAnimation.begin().thenLoop("disco_sol");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar = new ServerBossEvent(getType().getDescription(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_12);
    /** False while the constructors run: they already set the life. */
    private final boolean ready;

    // Server only, from here on.
    @Nullable
    private BlockPos altar;
    private final Set<UUID> fighters = new HashSet<>();
    private final Map<UUID, Integer> presence = new HashMap<>();
    private final Set<Integer> struck = new HashSet<>();
    /** What each player takes from it, with all that is theirs, and what all of them do. */
    private final Map<UUID, DamageGate> gates = new HashMap<>();
    private DamageGate gate = new DamageGate();
    /** Who answers for the blow that is landing right now. */
    @Nullable
    private UUID striker;
    /** Ticks in the air of each player. */
    private final Map<UUID, Integer> aloft = new HashMap<>();
    @Nullable
    private LivingEntity prey;
    private SunMove last = SunMove.NONE;
    /** What it jumped to the altar for. */
    private SunMove after = SunMove.NONE;
    private Vec3 leapFrom = Vec3.ZERO, leapTo = Vec3.ZERO, biteSpot = Vec3.ZERO;
    private int prowlSide = 1;
    private boolean hopped;
    /** Ticks since it woke up; it only runs with somebody in the arena. */
    private int clock;
    private int moveTick, warning, lastTick, restLeft, alone, crowd, shieldIn, sunIn, suns, chainLeft, chargesLeft, airIn;
    /** Where it was the last time it left a spot, and how long it has tried to leave this one. */
    private Vec3 anchor = Vec3.ZERO;
    private int still;
    private boolean warnedOfHeat;
    private boolean phaseOver, beaten;
    private float shield;
    @Nullable
    private LightShield dome;
    private Vec3 charge = Vec3.ZERO;
    private double chargeLeft;
    private List<SunMark> shelters = List.of();

    /** Client only: smoothed ground speed in blocks per second. */
    private float pace;

    public SunBoss(EntityType<? extends SunBoss> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        ready = true;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 3300).add(Attributes.ARMOR, 6).add(Attributes.ARMOR_TOUGHNESS, 4)
            .add(Attributes.MOVEMENT_SPEED, 0.34).add(Attributes.ATTACK_DAMAGE, 10).add(Attributes.FOLLOW_RANGE, 64)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1.5);
    }

    /** Called by the altar before it enters the world. */
    public void bind(BlockPos altar, Mode mode) {
        this.altar = altar;
        setMode(mode);
        entityData.set(PHASE, 1);
        fillLife(1, 1);
    }

    // ---- what it is up to

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MODE, 0);
        builder.define(PHASE, 1);
        builder.define(MOVE, 0);
        builder.define(TEMPO, 1F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MODE.equals(key)) refreshDimensions();
    }

    public Mode mode() {
        return Mode.values()[Mth.clamp(entityData.get(MODE), 0, 2)];
    }

    public void setMode(Mode mode) {
        entityData.set(MODE, mode.ordinal());
        refreshDimensions();
    }

    public int phase() {
        return entityData.get(PHASE);
    }

    public SunMove move() {
        return SunMove.values()[Mth.clamp(entityData.get(MOVE), 0, SunMove.values().length - 1)];
    }

    public float shield() {
        return shield;
    }

    /** Seconds of fight. */
    public int seconds() {
        return clock / 20;
    }

    /** For the admin command. */
    public void toSeconds(int seconds) {
        clock = Math.max(0, seconds) * 20;
    }

    /** Ticks since the arena began to burn; negative before that. */
    private int burning() {
        double after = CompanionConfig.BOSS_HEAT_AFTER.get() * Math.max(1, CompanionConfig.difficulty());
        return after <= 0 ? -1 : clock - (int) (after * 1200);
    }

    public Set<UUID> fighters() {
        return Set.copyOf(fighters);
    }

    /** Size of the drawing: the serene one is as big as the companion it will be. */
    public float scale() {
        return mode() == Mode.SERENE ? Species.OKAMI.scale() : SCALE;
    }

    /** The disc is a sun in the last phase. */
    public boolean hasSun() {
        return mode() == Mode.FIGHTING && phase() == SunRules.PHASES;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return switch (mode()) {
            case SERENE -> AS_COMPANION;
            case SLEEPING -> EntityDimensions.scalable(getType().getWidth(), 2.4F);
            case FIGHTING -> super.getDefaultDimensions(pose);
        };
    }

    @Nullable
    private SunAltarEntity altar(ServerLevel level) {
        return altar != null && level.getBlockEntity(altar) instanceof SunAltarEntity entity ? entity : null;
    }

    // ---- the fight begins and ends

    /** Wakes up. The one who touched the altar already counts as a fighter. */
    public void wake(@Nullable ServerPlayer by) {
        fighters.clear();
        presence.clear();
        if (by != null) fighters.add(by.getUUID());
        gate = new DamageGate();
        gates.clear();
        aloft.clear();
        phaseOver = beaten = false;
        alone = crowd = restLeft = clock = airIn = still = 0;
        warnedOfHeat = false;
        shield = 0;
        last = SunMove.NONE;
        setMode(Mode.FIGHTING);
        beginPhase(1);
    }

    private void beginPhase(int phase) {
        entityData.set(PHASE, phase);
        phaseOver = false;
        bar.setColor(phase < 3 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED);
        shieldIn = phase == 3 ? 0 : 30 * 20;
        sunIn = phase == 4 ? 0 : Integer.MAX_VALUE;
        suns = chainLeft = chargesLeft = 0;
        clearMarks();
        dropShield();
        start(SunMove.ROAR);
    }

    /** Back to bed with all its life. The altar calls it when nobody is left. */
    public void sleep() {
        calm(Mode.SLEEPING);
    }

    /** Beaten, but not dead. */
    public void surrender() {
        calm(Mode.SERENE);
        playSound(SoundEvents.WOLF_WHINE, 2, 0.6F);
    }

    private void calm(Mode mode) {
        clearMarks();
        dropShield();
        bar.removeAllPlayers();
        entityData.set(MOVE, SunMove.NONE.ordinal());
        entityData.set(PHASE, 1);
        prey = null;
        setTarget(null);
        navigation.stop();
        setDeltaMovement(Vec3.ZERO);
        removeAllEffects();
        fillLife(1, 1);
        setMode(mode);
        phaseOver = beaten = false;
        if (level() instanceof ServerLevel level && altar(level) instanceof SunAltarEntity home) goTo(level, home.nest(this));
    }

    private void goTo(ServerLevel level, Vec3 spot) {
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1, getZ(), 60, 1, 1, 1, 0.08);
        teleportTo(spot.x, spot.y, spot.z);
        if (altar != null) face(Vec3.atCenterOf(altar));
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1, getZ(), 60, 1, 1, 1, 0.08);
    }

    /** Sets the biggest life for this many players and fills it up to a fraction, without the limits of a blow. */
    private void fillLife(int players, float fraction) {
        double most = SunRules.life(CompanionConfig.BOSS_LIFE.get(), CompanionConfig.BOSS_LIFE_PER_PLAYER.get(), players, CompanionConfig.BOSS_MOST_PLAYERS.get());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(most * CompanionConfig.difficulty());
        super.setHealth(Math.max(1, fraction * getMaxHealth()));
    }

    /** For the admin command. */
    public void toPhase(int phase) {
        super.setHealth(Math.max(1, SunRules.ceiling(phase) * getMaxHealth()));
        beaten = false;
        beginPhase(phase);
    }

    /** For the admin command; the phase follows the life. */
    public void toLife(float life) {
        super.setHealth(Mth.clamp(life, 1, getMaxHealth()));
        int phase = SunRules.phaseAt(getHealth() / getMaxHealth());
        if (phase != phase()) beginPhase(phase);
    }

    // ---- being hurt

    /** Every loss of life goes through here, also the ones that other mods set directly. */
    @Override
    public void setHealth(float health) {
        float now = getHealth();
        if (!ready || level().isClientSide) {
            super.setHealth(health);
            return;
        }
        // Nothing but its own shield gives it life back.
        if (!(health < now) || !vulnerable()) return;
        float taken = allow(now - health), end = SunRules.end(phase(), getMaxHealth());
        // Against the end itself: blows that come every tick are allowed less than 1 each, and would never take the last one.
        if (taken > 0 && now - taken <= end) {
            if (phase() == SunRules.PHASES) beaten = true;
            else phaseOver = true;
        }
        super.setHealth(Math.max(end, now - taken));
    }

    /** What the player behind this blow, and all of them together, may still take now. Dizzy, it takes half as much again. */
    private float allow(float damage) {
        long now = level().getGameTime();
        double each = CompanionConfig.BOSS_CAP_SECOND.get() * (move() == SunMove.STUN ? 1.5 : 1);
        DamageGate own = striker == null ? null : gates.computeIfAbsent(striker, it -> new DamageGate());
        double all = gate.room(now, each * Mth.clamp(crowd, 1, CompanionConfig.BOSS_MOST_PLAYERS.get()));
        float taken = DamageGate.allow(damage, CompanionConfig.BOSS_CAP_HIT.get(), all, own == null ? all : own.room(now, each));
        gate.take(taken);
        if (own != null) own.take(taken);
        return taken;
    }

    private boolean vulnerable() {
        return mode() == Mode.FIGHTING && move() != SunMove.ROAR && shield <= 0 && !phaseOver && !beaten;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (source.is(DamageTypes.GENERIC_KILL)) return false;
        return mode() != Mode.FIGHTING || source.getEntity() == null || source.getEntity() == this || super.isInvulnerableTo(source);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel level)) return false;
        if (source.is(DamageTypes.GENERIC_KILL)) {
            // An admin's /kill: the altar makes another one.
            discard();
            return true;
        }
        if (isInvulnerableTo(source) || !(altar(level) instanceof SunAltarEntity home)) return false;
        UUID who = Masters.behind(source.getEntity());
        // From inside the arena, both the hand and whoever answers for it.
        if (!home.covers(source.getEntity().position(), 0.5) || who != null && home.players().stream().noneMatch(player -> player.getUUID().equals(who))) {
            if (who != null && level.getServer().getPlayerList().getPlayer(who) instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("mensagem.soberania_companheiros.fora_da_arena"), true);
            }
            return false;
        }
        if (who != null) fighters.add(who);
        striker = who;
        try {
            if (shield > 0) {
                hitShield(level, amount);
                return false;
            }
            // The gates already limit it: the blow of one does not shield it from the blow of another.
            invulnerableTime = 0;
            return vulnerable() && super.hurt(source, amount);
        } finally {
            striker = null;
        }
    }

    /** It never dies: at the end of its life it surrenders. */
    @Override
    public void die(DamageSource source) {
        if (getHealth() <= 0) super.setHealth(1);
    }

    /** What it gives is up to the altar: an ember and experience for each fighter. */
    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    // Nothing from other mods slows it, freezes it, stuns it, moves it, weakens it or heals it.

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.is(MobEffects.GLOWING);
    }

    @Override
    public boolean addEffect(MobEffectInstance effect, @Nullable Entity from) {
        return canBeAffected(effect) && super.addEffect(effect, from);
    }

    @Override
    public void forceAddEffect(MobEffectInstance effect, @Nullable Entity from) {
        if (canBeAffected(effect)) super.forceAddEffect(effect, from);
    }

    @Override
    public void heal(float life) {}

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public void setTicksFrozen(int ticks) {}

    @Override
    public void setNoAi(boolean none) {}

    @Override
    public void makeStuckInBlock(BlockState state, Vec3 slower) {}

    @Override
    public void push(double x, double y, double z) {}

    /** What others hung on its attributes goes away. */
    private void shakeOff() {
        for (var kind : List.of(Attributes.MOVEMENT_SPEED, Attributes.MAX_HEALTH, Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS, Attributes.GRAVITY, Attributes.SCALE)) {
            if (getAttribute(kind) != null && !getAttribute(kind).getModifiers().isEmpty()) getAttribute(kind).removeModifiers();
        }
        BuiltInRegistries.ATTRIBUTE.getHolder(OVERPOWERS).ifPresent(kind -> {
            if (getAttribute(kind) != null) getAttribute(kind).setBaseValue(1);
        });
    }

    // ---- the shield that has to be broken

    private void raiseShield(ServerLevel level) {
        shield = (float) (CompanionConfig.difficulty()
            * SunRules.life(CompanionConfig.BOSS_SHIELD.get(), CompanionConfig.BOSS_LIFE_PER_PLAYER.get(), crowd, CompanionConfig.BOSS_MOST_PLAYERS.get()));
        dome = LightShield.show(this);
        level.addFreshEntity(dome);
        playSound(SoundEvents.BEACON_ACTIVATE, 3, 0.7F);
    }

    private void hitShield(ServerLevel level, float amount) {
        shield -= allow(amount);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 2, getZ(), 10, 2, 1.5, 2, 0.05);
        playSound(SoundEvents.AMETHYST_BLOCK_HIT, 2, 0.8F);
        if (shield > 0) return;
        dropShield();
        playSound(SoundEvents.GLASS_BREAK, 3, 0.6F);
        clearMarks();
        start(SunMove.STUN);
    }

    private void dropShield() {
        shield = 0;
        if (dome != null) dome.discard();
        dome = null;
    }

    // ---- every tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) pace += ((float) Math.hypot(getX() - xo, getZ() - zo) * 20 - pace) * 0.4F;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        if (altar == null || level.isLoaded(altar) && (!(altar(level) instanceof SunAltarEntity owner) || owner.boss() != this)) {
            discard();
            return;
        }
        if (!(altar(level) instanceof SunAltarEntity home) || mode() != Mode.FIGHTING) return;
        List<ServerPlayer> players = home.players();
        if (players.isEmpty()) {
            if (++alone > 100) home.rest();
            return;
        }
        alone = 0;
        count(level, players);
        if (beaten) {
            home.won(fighters);
            return;
        }
        clock++;
        if (clock % 20 == 1) shakeOff();
        if (phaseOver) beginPhase(phase() + 1);
        keepInside(level, home);
        fight(level, home, players);
        reachFlyers(level, home, players);
        burn(level, home, players);
        bar.setProgress(getHealth() / getMaxHealth());
    }

    /** More players, more life, in the same proportion; it does not shrink when somebody falls. */
    private void count(ServerLevel level, List<ServerPlayer> players) {
        if (players.size() > crowd) {
            float fraction = crowd == 0 ? 1 : getHealth() / getMaxHealth();
            crowd = players.size();
            fillLife(crowd, fraction);
        }
        for (ServerPlayer player : players) if (presence.merge(player.getUUID(), 1, Integer::sum) == PRESENCE) fighters.add(player.getUUID());
        for (ServerPlayer seen : List.copyOf(bar.getPlayers())) if (!players.contains(seen)) bar.removePlayer(seen);
        players.forEach(bar::addPlayer);
    }

    private void keepInside(ServerLevel level, SunAltarEntity home) {
        Vec3 middle = home.middle(), off = position().subtract(middle);
        double reach = home.radius() - 2, out = off.horizontalDistance();
        if (out > reach + 6 || off.y < -3 || off.y > 9) {
            chargeLeft = 0;
            goTo(level, home.nest(this));
        } else if (out > reach) {
            chargeLeft = 0;
            setPos(middle.x + off.x / out * reach, getY(), middle.z + off.z / out * reach);
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }
    }

    // ---- the moves

    private void start(SunMove move) {
        entityData.set(MOVE, move.ordinal());
        moveTick = 0;
        warning = move.warning(phase(), CompanionConfig.difficulty());
        lastTick = move.tail == Integer.MAX_VALUE ? move.tail : warning + move.tail;
        struck.clear();
        navigation.stop();
        if (move.weight > 0) last = move;
        if (move == SunMove.NONE) {
            restLeft = SunRules.rest(phase(), CompanionConfig.difficulty(), burning() >= 0);
            chainLeft = SunRules.chain(phase());
            hopped = false;
            if (random.nextInt(3) == 0) prowlSide = -prowlSide;
            return;
        }
        // The crouch is one clip for three moves; its spring is at the tick of the charge.
        float clip = move == SunMove.BITE ? SunMove.CHARGE.blow : move.blow;
        entityData.set(TEMPO, move == SunMove.LEAP || warning == 0 ? 1 : clip / warning);
        if (move.clip != null) triggerAnim("acao", move.clip);
        if (move.disc != null) triggerAnim("disco", move.disc);
    }

    /** The move is over: rests, or goes straight into the next one. */
    private void finish(SunMove move) {
        if (move.weight > 0 && chainLeft > 0 && random.nextDouble() < SunRules.chainChance(phase())) {
            chainLeft--;
            choose();
        } else {
            start(SunMove.NONE);
        }
    }

    private void choose() {
        SunMove move = distanceToSqr(prey) < 13 * 13 && random.nextInt(4) == 0 ? SunMove.BITE : SunMove.draw(phase(), last, random.nextDouble());
        if (move == SunMove.CHARGE) chargesLeft = SunRules.charges(phase(), random.nextDouble()) - 1;
        start(move);
    }

    /** For the admin command: does a move right now. */
    public boolean force(SunMove move) {
        if (mode() != Mode.FIGHTING || move == SunMove.NONE || move() == SunMove.ROAR) return false;
        clearMarks();
        dropShield();
        if ((move == SunMove.SHIELD || move == SunMove.SUN) && level() instanceof ServerLevel level && altar(level) instanceof SunAltarEntity home) atAltar(home, move);
        else {
            if (move == SunMove.CHARGE) chargesLeft = SunRules.charges(phase(), random.nextDouble()) - 1;
            start(move);
        }
        return true;
    }

    private void fight(ServerLevel level, SunAltarEntity home, List<ServerPlayer> players) {
        if (prey == null || !prey.isAlive() || !players.contains(prey) || move() == SunMove.NONE && moveTick == 0) {
            prey = random.nextInt(5) < 3 ? players.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElseThrow() : players.get(random.nextInt(players.size()));
        }
        setTarget(prey);
        SunMove move = move();
        int tick = moveTick++;
        if (tick % 4 == 0 && move != SunMove.CHARGE && move != SunMove.LEAP) makeRoom(players);
        if (move == SunMove.NONE || move == SunMove.BITE || move == SunMove.CHARGE) still++;
        if (shieldIn > 0) shieldIn--;
        if (sunIn > 0) sunIn--;
        switch (move) {
            case NONE -> between(level, home, players, tick);
            case LEAP -> leap(level, home, players, tick);
            case ROAR -> {
                if (tick == 0) {
                    playSound(SoundEvents.WOLF_HOWL, 4, 0.5F);
                    playSound(SoundEvents.BLAZE_SHOOT, 3, 0.5F);
                }
                if (tick == 18) {
                    level.sendParticles(ParticleTypes.FLASH, getX(), getY() + 4, getZ(), 3, 1, 1, 1, 0);
                    level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 3, getZ(), 200, 2, 2, 2, 0.35);
                    pushAway(level);
                }
            }
            case BITE -> bite(level, tick);
            case CHARGE -> charge(level, home, tick);
            case SWEEP -> {
                if (tick == 0) mark(level, position(), 6.5F, warning, CompanionConfig.Blow.SWEEP);
                if (tick == warning) playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.4F);
            }
            case RAIN -> {
                watch();
                if (tick >= warning && (tick - warning) % 12 == 0 && tick <= warning + 24) rain(level, home, players, 2 + phase());
            }
            case WAVE -> {
                if (tick == 0) mark(level, position(), 3.5F, warning, CompanionConfig.Blow.WAVE);
                if (tick == warning) rain(level, home, players, phase());
                if (tick == warning || tick == warning + 14 && phase() >= 3) {
                    playSound(SoundEvents.GENERIC_EXPLODE.value(), 2, 0.7F);
                    level.addFreshEntity(SunMark.wave(this, ground(level, position()), (float) home.radius()));
                }
            }
            case SHIELD -> shielded(level, home, players, tick);
            case STUN -> {
                if (tick % 10 == 0) level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 4.5, getZ(), 4, 1, 0.3, 1, 0.02);
            }
            case SUN -> sun(level, home, players, tick);
        }
        if (move() == move && move != SunMove.NONE && move != SunMove.LEAP && moveTick > lastTick) finish(move);
    }

    /** Marks where the prey stands, crouches and jumps there, so that the spot ends up in front of its mouth. */
    private void bite(ServerLevel level, int tick) {
        int jump = warning - 8;
        if (tick == 0) {
            biteSpot = ground(level, prey.position());
            mark(level, biteSpot, 2.6F, warning, CompanionConfig.Blow.BITE);
            playSound(SoundEvents.WOLF_GROWL, 2, 0.5F);
        }
        if (tick < warning) face(biteSpot, 40);
        if (tick == jump) {
            entityData.set(TEMPO, 1F);
            triggerAnim("acao", POUNCE);
            Vec3 way = biteSpot.subtract(position()).multiply(1, 0, 1);
            double far = way.length() - 4.2;
            if (far > 0.5) setDeltaMovement(way.normalize().scale(Math.min(1.8, far / 4.8)).add(0, 0.25, 0));
        }
        if (tick == warning) playSound(SoundEvents.WOLF_GROWL, 2, 0.6F);
    }

    /** Prowls around its prey, out of its reach, until it is time for the next move. */
    private void between(ServerLevel level, SunAltarEntity home, List<ServerPlayer> players, int tick) {
        getLookControl().setLookAt(prey, 30, 30);
        double near = nearest(players, position());
        restLeft--;
        if (near < CLOSE && tick >= 4 && !hopped && onGround()) {
            hopped = true;
            hop(home, players);
            return;
        }
        if (hopped && !onGround()) return;
        if (stuck(level)) {
            atAltar(home, SunMove.NONE);
            return;
        }
        if (tick % 10 == 0) prowl(home, near);
        if (restLeft > 0) return;
        hopped = false;
        if (phase() >= 3 && shieldIn == 0) {
            shieldIn = CompanionConfig.BOSS_SHIELD_EVERY.get() * 20;
            atAltar(home, SunMove.SHIELD);
        } else if (phase() == 4 && sunIn == 0) {
            sunIn = SunRules.untilSun(suns, CompanionConfig.BOSS_SUN_EVERY.get(), CompanionConfig.BOSS_SUN_LEAST.get(), CompanionConfig.difficulty());
            atAltar(home, SunMove.SUN);
        } else {
            choose();
        }
    }

    /** Walled in, or caught by something: it has not left the spot for long. */
    private boolean stuck(ServerLevel level) {
        if (position().distanceToSqr(anchor) > 4) {
            anchor = position();
            still = 0;
        }
        if (still < STUCK && (clock % 10 != 0 || level.noBlockCollision(this, getBoundingBox().deflate(0.3)))) return false;
        still = 0;
        return true;
    }

    private static double nearest(List<ServerPlayer> players, Vec3 spot) {
        return players.stream().mapToDouble(player -> player.position().subtract(spot).horizontalDistance()).min().orElse(99);
    }

    /** Walks along a circle around its prey; turns the other way when the edge of the arena is ahead. */
    private void prowl(SunAltarEntity home, double near) {
        Vec3 out = position().subtract(prey.position()).multiply(1, 0, 1);
        double turn = Math.atan2(out.z, out.x);
        for (int tries = 0; tries < 4; tries++) {
            double ahead = turn + prowlSide * (0.6 + 0.5 * (tries / 2));
            Vec3 spot = prey.position().add(Math.cos(ahead) * PROWL, 0, Math.sin(ahead) * PROWL);
            if (spot.subtract(home.middle()).horizontalDistance() < home.radius() - 3) {
                navigation.moveTo(spot.x, getY(), spot.z, near < CLOSE || out.horizontalDistance() > PROWL + 5 ? 1.35 : 0.9);
                return;
            }
            prowlSide = -prowlSide;
        }
        Vec3 middle = home.middle();
        navigation.moveTo(middle.x + 2, getY(), middle.z, 1);
    }

    /** Springs back to where it is farthest from everybody. */
    private void hop(SunAltarEntity home, List<ServerPlayer> players) {
        Vec3 way = null;
        double best = -1;
        for (int i = 0; i < 16; i++) {
            Vec3 each = new Vec3(Math.cos(i * Math.PI / 8), 0, Math.sin(i * Math.PI / 8)), spot = position().add(each.scale(7));
            double room = nearest(players, spot);
            if (room > best && spot.subtract(home.middle()).horizontalDistance() < home.radius() - 2.5) {
                best = room;
                way = each;
            }
        }
        if (way == null) return;
        navigation.stop();
        watch();
        setDeltaMovement(way.x, 0.42, way.z);
        restLeft = Math.max(restLeft, 16);
        playSound(SoundEvents.GOAT_LONG_JUMP, 1.5F, 0.7F);
    }

    /** Does a move beside the altar, jumping there first if it is not there yet. */
    private void atAltar(SunAltarEntity home, SunMove move) {
        if (move != SunMove.NONE && position().subtract(home.middle()).horizontalDistance() < 5) {
            start(move);
            return;
        }
        start(SunMove.LEAP);
        after = move;
    }

    private void leap(ServerLevel level, SunAltarEntity home, List<ServerPlayer> players, int tick) {
        SunMove move = SunMove.LEAP;
        if (tick < move.blow) {
            face(home.middle());
            return;
        }
        if (tick == move.blow) {
            leapFrom = position();
            leapTo = home.middle().add(ALTAR_SIDE, 0, 0);
            double best = -1;
            for (int i = 0; i < 8; i++) {
                Vec3 spot = home.middle().add(Math.cos(i * Math.PI / 4) * ALTAR_SIDE, 0, Math.sin(i * Math.PI / 4) * ALTAR_SIDE);
                double room = nearest(players, spot);
                if (room > best) {
                    best = room;
                    leapTo = spot;
                }
            }
            leapTo = ground(level, leapTo);
            playSound(SoundEvents.GOAT_LONG_JUMP, 3, 0.5F);
        }
        float done = Math.min(1, (tick - move.blow) / (float) (move.tail - 2));
        Vec3 spot = leapFrom.lerp(leapTo, done);
        setPos(spot.x, spot.y + 14 * done * (1 - done), spot.z);
        setDeltaMovement(Vec3.ZERO);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1, getZ(), 6, 0.6, 0.4, 0.6, 0.02);
        if (tick < move.blow + move.tail) return;
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, 1.2F);
        start(after);
    }

    /** Nobody ends up inside its body, where they would see nothing but fur. */
    private void makeRoom(List<ServerPlayer> players) {
        Vec3 ahead = ahead(yBodyRot);
        for (ServerPlayer player : players) {
            Vec3 off = player.position().subtract(position());
            if (off.y < -1.5 || off.y > 4) continue;
            double along = Mth.clamp(off.x * ahead.x + off.z * ahead.z, -1.8, 2.6);
            Vec3 way = off.multiply(1, 0, 1).subtract(ahead.scale(along));
            if (way.lengthSqr() > 1.7 * 1.7) continue;
            way = way.lengthSqr() < 0.01 ? new Vec3(-ahead.z, 0, ahead.x) : way.normalize();
            player.push(way.x * 0.35, 0, way.z * 0.35);
            player.hurtMarked = true;
        }
    }

    private void charge(ServerLevel level, SunAltarEntity home, int tick) {
        if (tick == 0) {
            Vec3 way = prey.position().subtract(position()).multiply(1, 0, 1);
            charge = way.lengthSqr() < 0.01 ? ahead(yBodyRot) : way.normalize();
            // Past the prey, but never out of the arena.
            Vec3 off = position().subtract(home.middle());
            double along = off.x * charge.x + off.z * charge.z, reach = home.radius() - 2.5;
            double edge = -along + Math.sqrt(Math.max(0, along * along - off.horizontalDistanceSqr() + reach * reach));
            chargeLeft = Mth.clamp(way.length() + 6, Math.min(4, edge), Math.max(0, Math.min(26, edge)));
            level.addFreshEntity(SunMark.lane(this, ground(level, position()), charge, (float) chargeLeft + 2, SunRules.chargeSpeed(phase()), warning));
            playSound(SoundEvents.WOLF_GROWL, 3, 0.4F);
        }
        face(position().add(charge));
        if (tick < warning) return;
        if (tick == warning) playSound(SoundEvents.BLAZE_SHOOT, 3, 0.6F);
        if (chargeLeft <= 0) {
            // Its next charge comes as soon as it has turned.
            if (chargesLeft > 0 && tick > lastTick - 16) {
                chargesLeft--;
                start(SunMove.CHARGE);
            }
            return;
        }
        double speed = Math.min(chargeLeft, SunRules.chargeSpeed(phase()));
        chargeLeft -= speed;
        setDeltaMovement(charge.x * speed, getDeltaMovement().y, charge.z * speed);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.5, getZ(), 12, 0.8, 0.3, 0.8, 0.03);
        for (LivingEntity victim : victims(level, getBoundingBox().expandTowards(charge.scale(speed)).inflate(0.4))) {
            if (struck.add(victim.getId())) strike(victim, CompanionConfig.Blow.CHARGE, 1.4);
        }
        if (chargeLeft <= 0.01 || horizontalCollision && tick > warning + 1) {
            chargeLeft = 0;
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }
        lastTick = tick + SunMove.CHARGE.tail;
    }

    /** One sword over each player and some more around; the ring on the ground shows where before they fall. */
    private void rain(ServerLevel level, SunAltarEntity home, List<ServerPlayer> players, int more) {
        List<Vec3> spots = new ArrayList<>();
        int delay = SunRules.warning(SunRules.SWORD, SunRules.SWORD_LEAST, phase(), CompanionConfig.difficulty());
        for (ServerPlayer player : players) {
            spots.add(player.position());
            // From the third phase on, one more where they are running to.
            if (phase() >= 3) spots.add(ahead(home, player, delay));
        }
        for (int i = 0; i < more; i++) spots.add(home.somewhere(random, 2, home.radius() - 2));
        for (Vec3 spot : spots) {
            Vec3 ground = ground(level, spot);
            level.addFreshEntity(SunMark.circle(this, ground, 2.2F, delay, CompanionConfig.Blow.SWORD));
            level.addFreshEntity(new LightBlade(this, ground, delay));
        }
        playSound(SoundEvents.ILLUSIONER_CAST_SPELL, 3, 0.8F);
    }

    /** Where a player will be after these ticks, keeping the way they go, inside the arena. */
    private static Vec3 ahead(SunAltarEntity home, ServerPlayer player, int ticks) {
        Vec3 run = player.getKnownMovement().multiply(ticks, 0, ticks);
        if (run.length() > 14) run = run.normalize().scale(14);
        Vec3 off = player.position().add(run).subtract(home.middle());
        double out = off.horizontalDistance(), reach = home.radius() - 1;
        return home.middle().add(out > reach ? new Vec3(off.x / out * reach, off.y, off.z / out * reach) : off);
    }

    /** Whoever stays in the air gets the swords there, whatever else is going on. */
    private void reachFlyers(ServerLevel level, SunAltarEntity home, List<ServerPlayer> players) {
        if (airIn > 0) airIn--;
        if (clock % 5 != 0 || move() == SunMove.ROAR) return;
        int delay = SunRules.warning(SunRules.SWORD, SunRules.SWORD_LEAST, phase(), CompanionConfig.difficulty());
        List<Vec3> spots = new ArrayList<>();
        for (ServerPlayer player : players) {
            boolean flying = !player.onGround() && player.getY() - ground(level, player.position()).y > FLYING;
            if (aloft.merge(player.getUUID(), 5, (before, more) -> flying ? before + more : 0) < ALOFT || airIn > 0) continue;
            Vec3 there = ahead(home, player, delay);
            spots.add(player.position());
            spots.add(there);
            spots.add(player.position().lerp(there, 0.5).add(random.nextInt(7) - 3, 0, random.nextInt(7) - 3));
        }
        if (spots.isEmpty()) return;
        airIn = delay + 16;
        for (Vec3 spot : spots) {
            level.addFreshEntity(SunMark.airCircle(this, spot, 2.6F, delay, CompanionConfig.Blow.SWORD));
            level.addFreshEntity(new LightBlade(this, spot, delay));
        }
        playSound(SoundEvents.ILLUSIONER_CAST_SPELL, 3, 1.1F);
    }

    /** After too long a fight the arena itself burns, more and more. */
    private void burn(ServerLevel level, SunAltarEntity home, List<ServerPlayer> players) {
        int ticks = burning();
        if (ticks < 0) return;
        if (!warnedOfHeat) {
            warnedOfHeat = true;
            players.forEach(player -> player.displayClientMessage(Component.translatable("mensagem.soberania_companheiros.esquentando"), false));
            playSound(SoundEvents.BEACON_DEACTIVATE, 4, 0.5F);
        }
        if (ticks % 4 == 0) {
            Vec3 spot = ground(level, home.somewhere(random, 1, home.radius()));
            level.sendParticles(ParticleTypes.LAVA, spot.x, spot.y + 0.2, spot.z, 3, 1, 0.1, 1, 0);
            level.sendParticles(ParticleTypes.FLAME, spot.x, spot.y + 0.2, spot.z, 12, 1.5, 0.1, 1.5, 0.02);
        }
        if (ticks < SunRules.HEAT_WARNING || ticks % SunRules.HEAT_EVERY != 0) return;
        double share = SunRules.heat(CompanionConfig.BOSS_HEAT.get(), ticks - SunRules.HEAT_WARNING, CompanionConfig.difficulty());
        for (ServerPlayer player : players) SunHit.land(this, player, CompanionConfig.Blow.HEAT, 0, share);
    }

    private void shielded(ServerLevel level, SunAltarEntity home, List<ServerPlayer> players, int tick) {
        int time = CompanionConfig.BOSS_SHIELD_SECONDS.get() * 20;
        if (tick == 0) {
            if (CompanionConfig.BOSS_SHIELD.get() <= 0) {
                start(SunMove.NONE);
                return;
            }
            raiseShield(level);
            players.forEach(player -> player.displayClientMessage(Component.translatable("mensagem.soberania_companheiros.quebre_o_escudo"), true));
        }
        watch();
        if (tick % 60 == 40 && tick < time - SunRules.BURST) rain(level, home, players, 2);
        if (tick == time - SunRules.BURST) mark(level, position(), 10, SunRules.BURST, CompanionConfig.Blow.BURST);
        if (tick < time) return;
        dropShield();
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 3, 0.6F);
        // Not broken in time: it gets a little life back, never beyond where the phase began.
        super.setHealth(Math.max(getHealth(), Math.min(getHealth() + CompanionConfig.BOSS_SHIELD_HEAL.get().floatValue() * getMaxHealth(), SunRules.ceiling(phase()) * getMaxHealth())));
        start(SunMove.NONE);
    }

    /** The whole arena burns, except for the circles of pale light. */
    private void sun(ServerLevel level, SunAltarEntity home, List<ServerPlayer> players, int tick) {
        if (tick == 0) {
            shelters = new ArrayList<>();
            int wanted = Mth.clamp(players.size() + 2 - suns, Math.min(players.size() + 1, 5), 6);
            List<Vec3> spots = new ArrayList<>();
            for (int tries = 0; tries < 240 && spots.size() < wanted; tries++) {
                // The first ones where each player can get to in time; the others anywhere.
                Vec3 spot = home.somewhere(random, 6, home.radius() - 4);
                if (tries < 160 && spots.size() < players.size() && spot.subtract(players.get(spots.size()).position()).horizontalDistance() > SunRules.SHELTER_REACH) continue;
                if (spots.stream().allMatch(other -> other.subtract(spot).horizontalDistanceSqr() > 64)) spots.add(spot);
            }
            for (Vec3 spot : spots) {
                Vec3 off = spot.subtract(home.middle()).normalize().scale(SunRules.shelterSpeed(suns) * (random.nextBoolean() ? 1 : -1));
                shelters.add(SunMark.shelter(this, ground(level, spot), (float) SunRules.shelter(suns), warning, new Vec3(-off.z, 0, off.x)));
            }
            shelters.forEach(level::addFreshEntity);
            suns++;
            // Beside the altar, not on top of it.
            Vec3 middle = home.middle();
            level.addFreshEntity(SunMark.blaze(this, new Vec3(middle.x, ground(level, middle.add(1.5, 0, 0)).y, middle.z), (float) home.radius(), warning));
            playSound(SoundEvents.BEACON_POWER_SELECT, 4, 0.5F);
            players.forEach(player -> player.displayClientMessage(Component.translatable("mensagem.soberania_companheiros.va_para_a_luz"), true));
        }
        if (tick != warning) return;
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 4, 0.5F);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 5, getZ(), 300, 1, 1, 1, 0.8);
        Vec3 middle = home.middle();
        for (LivingEntity victim : victims(level, new AABB(middle, middle).inflate(home.radius() + 1, 0, home.radius() + 1).expandTowards(0, home.height(), 0).expandTowards(0, -3, 0))) {
            if (home.covers(victim.position(), 0) && shelters.stream().noneMatch(shelter -> shelter.holds(victim))) {
                strike(victim, CompanionConfig.Blow.SUN, 0.3);
            }
        }
    }

    // ---- helpers of the moves

    private void mark(ServerLevel level, Vec3 where, float radius, int delay, CompanionConfig.Blow blow) {
        level.addFreshEntity(SunMark.circle(this, ground(level, where), radius, delay, blow));
    }

    private void clearMarks() {
        if (!(level() instanceof ServerLevel level)) return;
        AABB around = getBoundingBox().inflate(80);
        level.getEntitiesOfClass(SunMark.class, around, mark -> mark.isFrom(this)).forEach(Entity::discard);
        level.getEntitiesOfClass(LightBlade.class, around, blade -> blade.getOwner() == this).forEach(Entity::discard);
    }

    private void watch() {
        if (prey != null) face(prey.position());
    }

    private void face(Vec3 spot) {
        face(spot, mode() == Mode.FIGHTING ? 14 : 180);
    }

    /** Turns towards a spot, at most this many degrees in a tick. */
    private void face(Vec3 spot, float most) {
        Vec3 way = spot.subtract(position());
        if (way.horizontalDistanceSqr() < 0.01) return;
        float yaw = Mth.approachDegrees(getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90, most);
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    private static Vec3 ahead(float yaw) {
        return Vec3.directionFromRotation(0, yaw);
    }

    /** The floor under a spot of the arena. */
    private Vec3 ground(ServerLevel level, Vec3 spot) {
        Vec3 from = new Vec3(spot.x, Math.max(spot.y, getY()) + 1.5, spot.z);
        HitResult hit = level.clip(new ClipContext(from, from.add(0, -12, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS ? new Vec3(spot.x, getY(), spot.z) : hit.getLocation();
    }

    private void pushAway(ServerLevel level) {
        for (LivingEntity near : victims(level, getBoundingBox().inflate(5, 1, 5))) shove(near, 1.2);
    }

    private void shove(LivingEntity victim, double strength) {
        Vec3 way = victim.position().subtract(position());
        victim.knockback(strength, -way.x, -way.z);
        victim.hurtMarked = true;
    }

    /** Everybody the blows reach: players and whoever came with them. */
    List<LivingEntity> victims(ServerLevel level, AABB area) {
        return level.getEntitiesOfClass(LivingEntity.class, area, it -> it != this && it.isAlive() && !it.isSpectator() && !(it instanceof SunBoss) && !(it instanceof ArmorStand));
    }

    void strike(LivingEntity victim, CompanionConfig.Blow blow, double push) {
        if (!SunHit.land(this, victim, blow, CompanionConfig.damage(blow), CompanionConfig.share(blow))) return;
        if (push > 0) shove(victim, push);
        // The blows reach a little past the arena; who only watches from there did not fight.
        if (victim instanceof Player player && level() instanceof ServerLevel level && altar(level) instanceof SunAltarEntity home && home.covers(player.position(), 0)) {
            fighters.add(player.getUUID());
        }
    }

    // ---- what it does not take part in

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (mode() == Mode.FIGHTING || !(level() instanceof ServerLevel level)) return InteractionResult.sidedSuccess(level().isClientSide);
        if (player instanceof ServerPlayer who && altar(level) instanceof SunAltarEntity home) SunPact.offer(who, home, this, player.getItemInHand(hand));
        return InteractionResult.SUCCESS;
    }

    @Override
    public void setCustomName(@Nullable Component name) {}

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void knockback(double strength, double x, double z) {}

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return mode() == Mode.FIGHTING && super.canBeSeenAsEnemy();
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            bar.removeAllPlayers();
            clearMarks();
            dropShield();
        }
        super.remove(reason);
    }

    // ---- sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return mode() == Mode.FIGHTING ? SoundEvents.WOLF_GROWL : SoundEvents.FOX_SLEEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOLF_HURT;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.55F;
    }

    @Override
    protected float getSoundVolume() {
        return mode() == Mode.FIGHTING ? 2 : 0.6F;
    }

    // ---- animation

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(8);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "corpo", 8, this::stance).setAnimationSpeedHandler(SunBoss::playback));
        AnimationController<SunBoss> disc = new AnimationController<>(this, "disco", 6, state -> state.setAndContinue(hasSun() ? SUN : DISC));
        // Its slow turn keeps its own pace.
        disc.setAnimationSpeedHandler(boss -> boss.move().disc == null ? 1 : boss.tempo());
        AnimationController<SunBoss> act = new AnimationController<>(this, "acao", 3, state -> PlayState.STOP);
        act.setAnimationSpeedHandler(SunBoss::tempo).triggerableAnim(POUNCE, RawAnimation.begin().thenPlay(POUNCE));
        for (SunMove move : SunMove.values()) {
            if (move.clip != null) act.triggerableAnim(move.clip, RawAnimation.begin().thenPlay(move.clip));
            if (move.disc != null) disc.triggerableAnim(move.disc, RawAnimation.begin().thenPlay(move.disc));
        }
        controllers.add(disc, act);
    }

    private PlayState stance(AnimationState<SunBoss> state) {
        if (mode() != Mode.FIGHTING) return state.setAndContinue(mode() == Mode.SERENE ? CALM : ASLEEP);
        if (move() == SunMove.STUN) return state.setAndContinue(DIZZY);
        if (pace < 0.4F) return state.setAndContinue(IDLE);
        return state.setAndContinue(runs() ? RUN : WALK);
    }

    private double tempo() {
        return entityData.get(TEMPO);
    }

    private float size() {
        return SCALE / Species.OKAMI.scale();
    }

    private boolean runs() {
        return pace > Species.OKAMI.walkPace * size() * 1.8F;
    }

    private double playback() {
        if (mode() != Mode.FIGHTING || move() == SunMove.STUN || pace < 0.4F) return 1;
        return Mth.clamp(pace / ((runs() ? Species.OKAMI.runPace : Species.OKAMI.walkPace) * size()), 0.4F, 2F);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
