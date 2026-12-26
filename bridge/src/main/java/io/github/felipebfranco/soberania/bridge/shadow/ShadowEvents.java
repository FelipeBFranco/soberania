package io.github.felipebfranco.soberania.bridge.shadow;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.AnimalTameEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobDespawnEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.living.MobSplitEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Where the shadow legions meet the game: every rule about what a shadow may do, and what may be done to it. */
public final class ShadowEvents {
    private ShadowEvents() {}

    // Harm.

    /** First of all: who may hurt whom. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        DamageSource source = event.getSource();
        RaisedShadow hurt = Legions.raised(victim);
        if (hurt != null && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            && (!hurt.risen || isNuisance(source) || source.getEntity() != null && Legions.isFriend(hurt.owner, source.getEntity()))) {
            event.setCanceled(true);
            return;
        }
        RaisedShadow striker = Legions.behind(source.getEntity());
        if (striker == null) striker = Legions.behind(source.getDirectEntity());
        if (striker == null) return;
        if (victim == striker.mob) return;
        if (!Legions.isFoe(striker.owner, victim)) event.setCanceled(true);
        else event.setAmount(event.getAmount() * striker.strength);
    }

    /** Small deaths of a creature taken out of its place, that teach nothing about a fight. */
    private static boolean isNuisance(DamageSource source) {
        return source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.DRY_OUT) || source.is(DamageTypes.CRAMMING);
    }

    /** Whoever is still in the fight after the other rules is somebody's foe. */
    @SubscribeEvent
    public static void onQuarrel(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        Entity striker = event.getSource().getEntity();
        if (victim.level().isClientSide() || striker == null || striker == victim) return;
        if (victim instanceof ServerPlayer bearer) Legions.quarrel(bearer.getUUID(), striker);
        if (striker instanceof ServerPlayer bearer) Legions.quarrel(bearer.getUUID(), victim);
        RaisedShadow hurt = Legions.raised(victim);
        if (hurt != null) Legions.quarrel(hurt.owner, striker);
    }

    /** Last of all, after armor and everything else: the shield of the bearer, and the end of a shadow without a death. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getNewDamage() <= 0) return;
        RaisedShadow hurt = Legions.raised(victim);
        if (hurt != null) {
            if (event.getNewDamage() < victim.getHealth() + victim.getAbsorptionAmount()) return;
            event.setNewDamage(0);
            Legions.fall(hurt);
        } else if (victim instanceof ServerPlayer bearer && BridgeConfig.SHADOW_SHIELD.get()
            && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setNewDamage(Legions.shield(bearer, event.getNewDamage()));
        }
    }

    @SubscribeEvent
    public static void onDamageDone(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0) return;
        RaisedShadow striker = Legions.behind(event.getSource().getEntity());
        if (striker == null || striker.mob.getServer() == null) return;
        striker.lastBlow = striker.mob.getServer().getTickCount();
        // A foe that only runs away is not forgotten while they are still at it.
        Legions.quarrel(striker.owner, event.getEntity());
    }

    /** Some mods kill without going through the damage. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onShadowDeath(LivingDeathEvent event) {
        RaisedShadow dead = event.getEntity().level().isClientSide() ? null : Legions.raised(event.getEntity());
        if (dead == null) return;
        event.setCanceled(true);
        Legions.fall(dead);
    }

    /** Nothing after this can still save the victim. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        if (victim instanceof ServerPlayer bearer) {
            Legions.hide(bearer, true);
            return;
        }
        RaisedShadow killer = Legions.behind(event.getSource().getEntity());
        if (killer != null) Legions.learnFromKill(killer);
        ServerPlayer bearer = event.getSource().getEntity() instanceof ServerPlayer player ? player : victim.getKillCredit() instanceof ServerPlayer player ? player : null;
        if (bearer != null && victim instanceof Mob creature) Legions.collect(bearer, creature);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDrops(LivingDropsEvent event) {
        if (Legions.isShadow(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onExperience(LivingExperienceDropEvent event) {
        if (Legions.isShadow(event.getEntity())) event.setCanceled(true);
    }

    /** A shadow only turns on the legion's foes, and peaceful creatures only turn on a shadow that hurt them. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target == null || event.getEntity().level().isClientSide()) return;
        RaisedShadow hunter = Legions.raised(event.getEntity());
        if (hunter != null) {
            if (!Legions.isFoe(hunter.owner, target)) event.setCanceled(true);
            return;
        }
        RaisedShadow prey = Legions.raised(target);
        if (prey != null && !(event.getEntity() instanceof Enemy) && !Legions.isFoe(prey.owner, event.getEntity())) event.setCanceled(true);
    }

    /** The witch's bad potions and the warden's darkness are not for friends. */
    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        RaisedShadow source = event.getEffectInstance() == null ? null : Legions.behind(event.getEffectSource());
        if (source != null && event.getEffectInstance().getEffect().value().getCategory() == MobEffectCategory.HARMFUL && !Legions.isFoe(source.owner, event.getEntity())) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    // The world stays as it is.

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGriefing(EntityMobGriefingEvent event) {
        if (Legions.behind(event.getEntity()) != null) event.setCanGrief(false);
    }

    @SubscribeEvent
    public static void onDestroyBlock(LivingDestroyBlockEvent event) {
        if (Legions.isShadow(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel().isClientSide()) return;
        RaisedShadow source = Legions.behind(event.getExplosion().getDirectSourceEntity());
        if (source == null) source = Legions.behind(event.getExplosion().getIndirectSourceEntity());
        if (source == null) return;
        RaisedShadow bomber = source;
        event.getAffectedBlocks().clear();
        event.getAffectedEntities().removeIf(entity -> !(entity instanceof LivingEntity) || !Legions.isFoe(bomber.owner, entity));
    }

    // Nobody keeps one.

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!isUntouchable(event.getTarget())) return;
        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteractAt(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!isUntouchable(event.getTarget())) return;
        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
    }

    private static boolean isUntouchable(Entity target) {
        return !target.level().isClientSide() && Legions.isShadow(target);
    }

    @SubscribeEvent
    public static void onMount(EntityMountEvent event) {
        if (event.isMounting() && !event.getLevel().isClientSide()
            && (Legions.isShadow(event.getEntityMounting()) || event.getEntityBeingMounted() != null && Legions.isShadow(event.getEntityBeingMounted()))) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTame(AnimalTameEvent event) {
        if (Legions.isShadow(event.getAnimal())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBreed(BabyEntitySpawnEvent event) {
        if (Legions.isShadow(event.getParentA()) || Legions.isShadow(event.getParentB())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onConvert(LivingConversionEvent.Pre event) {
        if (Legions.isShadow(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onSplit(MobSplitEvent event) {
        if (Legions.isShadow(event.getParent())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (Legions.isShadow(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDespawn(MobDespawnEvent event) {
        if (Legions.isShadow(event.getEntity())) event.setResult(MobDespawnEvent.Result.DENY);
    }

    /** What a crash left behind never comes back, and a shadow brings nobody along. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        Entity entity = event.getEntity();
        boolean leftBehind = event.loadedFromDisk() && entity instanceof Mob && entity.getPersistentData().contains(Legions.MARK) && !Legions.isShadow(entity);
        boolean helper = entity instanceof Mob && entity instanceof TraceableEntity && !Legions.isShadow(entity) && Legions.behind(entity) != null;
        if (leftBehind || helper) event.setCanceled(true);
    }

    // Time, and the bearer coming and going.

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Legions.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Legions.leave(player);
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Legions.hide(player, false);
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        Legions.stop();
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        Legions.stop();
    }
}
