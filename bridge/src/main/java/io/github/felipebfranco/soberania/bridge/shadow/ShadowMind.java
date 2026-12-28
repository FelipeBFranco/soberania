package io.github.felipebfranco.soberania.bridge.shadow;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

/**
 * The will of a shadow, laid over whatever mind its kind has. It chooses nobody by itself: it follows its owner and fights whom the
 * legion points at. A creature fights its own way when it has one; a cow, a fish, or anything whose way does not work, just hits.
 */
final class ShadowMind {
    private static final double FOLLOW_FROM = 7, FOLLOW_UNTIL = 3.5;
    private static final double SPEED = 1.25;
    /** Too far to walk. Far on purpose: it has to be free to go after its foe. */
    static final double LOST = 100;
    /** This long without hurting its foe, and it goes for the simple hit. */
    private static final int PATIENCE = 100;
    private static final int BLOW_EVERY = 20;
    /** Simple hits it had to use before it is clear that its own way does not work here. */
    private static final int GIVE_UP = 3;

    /** Parts of the names of goals that would make it run away, wander off, breed or eat the world. */
    private static final List<String> UNWANTED = List.of("Panic", "Avoid", "Tempt", "Breed", "FollowParent", "EatBlock", "MoveToBlock", "RemoveBlock", "BreakDoor",
        "FleeSun", "RestrictSun", "FollowOwner", "SitWhenOrdered", "TradeWithPlayer", "LookAtTradingPlayer", "TakeBlock", "LeaveBlock", "LayEgg", "GoHome", "RaidGarden", "BegGoal",
        "EnterHive", "GoToHive", "GoToKnownFlower", "Pollinate", "GrowCrop", "LocateHive", "MoveThroughVillage", "MoveBackToVillage", "Patrol", "Celebrate",
        "HoldGround", "ObtainRaidLeaderBanner", "Sleep", "Steal", "Despawn", "Flee");
    /** Parts of the names of goals that fight. */
    private static final List<String> FIGHTS = List.of("Attack", "Melee", "Shoot", "Swell", "Charge", "Spell", "Swoop", "Ranged", "Cast", "Fireball", "Sweep", "Beam", "Slam", "Skill");

    private ShadowMind() {}

    static void tame(RaisedShadow raised) {
        Mob mob = raised.mob;
        mob.targetSelector.removeAllGoals(goal -> true);
        mob.goalSelector.removeAllGoals(goal -> named(goal, UNWANTED));
        boolean fights = mob.goalSelector.getAvailableGoals().stream().anyMatch(goal -> named(goal.getGoal(), FIGHTS))
            || mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED);
        mob.goalSelector.addGoal(0, new Fight(raised, fights));
        mob.goalSelector.addGoal(2, new Follow(raised));
    }

    private static boolean named(Goal goal, List<String> parts) {
        for (Class<?> kind = goal.getClass(); kind != null && kind != Goal.class; kind = kind.getSuperclass()) {
            String name = kind.getSimpleName();
            for (String part : parts) if (name.contains(part)) return true;
        }
        return false;
    }

    /** Points it at a foe, or at nobody. Called now and then: some minds forget their target on their own. */
    static void aim(RaisedShadow raised, @Nullable LivingEntity foe, int now) {
        Mob mob = raised.mob;
        if (raised.foe != foe) {
            raised.foe = foe;
            raised.lastBlow = now;
        }
        if (mob.getTarget() != foe) mob.setTarget(foe);
        Brain<?> brain = mob.getBrain();
        if (brain.checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
            if (foe == null) brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
            else if (brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) != foe) brain.setMemory(MemoryModuleType.ATTACK_TARGET, foe);
        }
        if (foe == null) {
            if (mob instanceof NeutralMob neutral) neutral.stopBeingAngry();
        } else if (mob instanceof Warden warden) {
            warden.increaseAngerAt(foe, 100, false);
        }
        // Bored for a minute, a warden digs itself away for good.
        if (mob instanceof Warden) brain.setMemoryWithExpiry(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE, 1200);
    }

    /** Every tick: some minds point at whoever they like without asking. */
    static void restrain(RaisedShadow raised) {
        Mob mob = raised.mob;
        LivingEntity target = mob.getTarget();
        if (target != null && target != raised.foe && !Legions.isFoe(raised.owner, target)) mob.setTarget(raised.foe);
        Brain<?> brain = mob.getBrain();
        if (!brain.checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT)) return;
        LivingEntity wanted = brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
        if (wanted != null && !Legions.isFoe(raised.owner, wanted)) brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }

    /** Brings it back next to its owner when it got lost, or when the world stands still around it and it could not walk back. */
    static void keepClose(RaisedShadow raised, ServerPlayer owner) {
        Mob mob = raised.mob;
        if (mob.isPassenger() || !isAwake(owner, owner.blockPosition()) || !isLost(mob, owner) && isAwake(owner, mob.blockPosition())) return;
        bring(mob, owner);
    }

    /** Every tick: when its owner jumps across the map, the ground under it goes to sleep before it is time to think. */
    static void catchUp(RaisedShadow raised, ServerPlayer owner) {
        if (raised.mob.level() == owner.level() && !raised.mob.isPassenger() && isLost(raised.mob, owner) && isAwake(owner, owner.blockPosition())) bring(raised.mob, owner);
    }

    /** The bearer may build right where it stands. */
    static void breakFree(RaisedShadow raised, ServerPlayer owner) {
        Mob mob = raised.mob;
        if (mob.noPhysics || mob.isPassenger() || !mob.isInWall() || !isAwake(owner, owner.blockPosition())) return;
        Vec3 spot = roomNear(owner, mob, mob.getRandom());
        if (spot != null) bring(mob, spot);
    }

    /** Creatures move there. Right after a long jump, not even the owner's own place is awake yet. */
    static boolean isAwake(ServerPlayer owner, BlockPos pos) {
        return owner.serverLevel().isPositionEntityTicking(pos);
    }

    private static boolean isLost(Mob mob, ServerPlayer owner) {
        return mob.distanceToSqr(owner) > LOST * LOST;
    }

    private static void bring(Mob mob, ServerPlayer owner) {
        bring(mob, spotNear(owner, mob, mob.getRandom()));
    }

    private static void bring(Mob mob, Vec3 spot) {
        mob.getNavigation().stop();
        mob.setDeltaMovement(Vec3.ZERO);
        mob.fallDistance = 0;
        mob.teleportTo(spot.x, spot.y, spot.z);
    }

    /** Somewhere on the ground around the owner where it fits; the owner's own place if there is none. */
    static Vec3 spotNear(ServerPlayer owner, Mob mob, RandomSource random) {
        Vec3 spot = roomNear(owner, mob, random);
        return spot != null ? spot : owner.position();
    }

    @Nullable
    private static Vec3 roomNear(ServerPlayer owner, Mob mob, RandomSource random) {
        double reach = 2 + mob.getBbWidth() / 2;
        double start = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 12; i++) {
            double angle = start + i * Math.PI * 2 / 12;
            Vec3 spot = groundAt(owner, mob, owner.getX() + Math.cos(angle) * reach, owner.getZ() + Math.sin(angle) * reach);
            if (spot != null) return spot;
        }
        return null;
    }

    @Nullable
    static Vec3 groundAt(ServerPlayer owner, Mob mob, double x, double z) {
        ServerLevel level = owner.serverLevel();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy : new int[] {0, 1, -1, 2, -2, 3, -3}) {
            pos.set(x, owner.getY() + dy, z);
            double floor = level.getBlockFloorHeight(pos);
            if (!Double.isFinite(floor)) continue;
            double y = pos.getY() + floor;
            AABB box = mob.getDimensions(mob.getPose()).makeBoundingBox(x, y + 1.0E-3, z);
            if (level.noCollision(mob, box)) return new Vec3(x, y, z);
        }
        return null;
    }

    private static int now(Mob mob) {
        MinecraftServer server = mob.getServer();
        return server == null ? 0 : server.getTickCount();
    }

    /** Runs after the foe and hits it. */
    private static final class Fight extends Goal {
        private final RaisedShadow raised;
        private final Mob mob;
        private final boolean hasItsWay;
        private int path, blow, simpleHits;

        Fight(RaisedShadow raised, boolean hasItsWay) {
            this.raised = raised;
            this.mob = raised.mob;
            this.hasItsWay = hasItsWay;
            // A slime only jumps: its own goals already jump at the target.
            if (!(mob instanceof Slime)) setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity foe = raised.foe;
            return foe != null && foe.isAlive() && raised.risen && (!hasItsWay || simpleHits >= GIVE_UP || mob instanceof Slime || now(mob) - raised.lastBlow > PATIENCE);
        }

        @Override
        public void start() {
            path = 0;
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity foe = raised.foe;
            if (foe == null) return;
            boolean near = mob.getBoundingBox().inflate(0.9, 0.6, 0.9).intersects(foe.getBoundingBox());
            if (!(mob instanceof Slime)) {
                mob.getLookControl().setLookAt(foe, 30, 30);
                if (near) mob.getNavigation().stop();
                else if (--path <= 0) {
                    path = 10;
                    mob.getNavigation().moveTo(foe, SPEED);
                }
            }
            if (blow > 0) blow--;
            if (!near || blow > 0) return;
            blow = BLOW_EVERY;
            simpleHits++;
            mob.swing(InteractionHand.MAIN_HAND);
            foe.hurt(mob.damageSources().mobAttack(mob), raised.shadow.blow());
        }
    }

    /** Walks behind its owner when there is nobody to fight. */
    private static final class Follow extends Goal {
        private final RaisedShadow raised;
        private final Mob mob;
        private int path;

        Follow(RaisedShadow raised) {
            this.raised = raised;
            this.mob = raised.mob;
            if (!(mob instanceof Slime)) setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Nullable
        private ServerPlayer owner() {
            MinecraftServer server = mob.getServer();
            ServerPlayer owner = server == null ? null : server.getPlayerList().getPlayer(raised.owner);
            return owner != null && owner.level() == mob.level() ? owner : null;
        }

        private boolean isBeyond(double distance) {
            ServerPlayer owner = owner();
            double reach = distance + mob.getBbWidth() / 2;
            return owner != null && mob.distanceToSqr(owner) > reach * reach;
        }

        @Override
        public boolean canUse() {
            return raised.foe == null && raised.risen && isBeyond(FOLLOW_FROM);
        }

        @Override
        public boolean canContinueToUse() {
            return raised.foe == null && isBeyond(FOLLOW_UNTIL);
        }

        @Override
        public void start() {
            path = 0;
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            ServerPlayer owner = owner();
            if (owner == null) return;
            // A mind of its own may want to go somewhere else.
            mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            if (mob instanceof Slime) {
                mob.lookAt(owner, 30, 30);
                return;
            }
            mob.getLookControl().setLookAt(owner, 10, mob.getMaxHeadXRot());
            if (--path <= 0) {
                path = 5;
                mob.getNavigation().moveTo(owner, SPEED);
            }
        }
    }
}
