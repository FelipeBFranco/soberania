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
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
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
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.MobDespawnEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.living.MobSplitEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.UUID;

/** Where the shadow legions meet the game: every rule about what a shadow may do, and what may be done to it. */
public final class ShadowEvents {
    private ShadowEvents() {}

    // Harm.

    /** First of all: who may hurt whom. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !Legions.awake()) return;
        DamageSource source = event.getSource();
        UUID legion = ShadowTies.legionBehind(source, victim);
        RaisedShadow hurt = Legions.raised(victim);
        if (hurt != null && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            && (!hurt.risen || isNuisance(source) || isFromFriend(source, hurt.owner) || legion != null && ShadowTies.areAllies(hurt.owner, legion))) {
            event.setCanceled(true);
            return;
        }
        if (legion == null || victim == source.getEntity()) return;
        if (!Legions.isFoe(legion, victim)) {
            event.setCanceled(true);
            return;
        }
        ShadowTies.struck();
        RaisedShadow striker = Legions.behind(source.getEntity());
        if (striker == null) striker = Legions.behind(source.getDirectEntity());
        if (striker != null) event.setAmount(event.getAmount() * striker.strength);
    }

    private static boolean isFromFriend(DamageSource source, UUID owner) {
        return ShadowTies.isFriend(owner, source.getEntity()) || ShadowTies.isFriend(owner, source.getDirectEntity());
    }

    /** Small deaths of a creature taken out of its place, that teach nothing about a fight. */
    private static boolean isNuisance(DamageSource source) {
        return source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.DRY_OUT) || source.is(DamageTypes.CRAMMING);
    }

    /** Whoever is still in the fight after the other rules is somebody's foe. */
    @SubscribeEvent
    public static void onQuarrel(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        Entity striker = event.getSource().getEntity() != null ? event.getSource().getEntity() : event.getSource().getDirectEntity();
        if (striker == null || striker == victim) return;
        RaisedShadow hurt = Legions.raised(victim);
        if (hurt != null) Legions.strikeBack(hurt.owner, striker);
        else if (victim instanceof ServerPlayer bearer) {
            Legions.quarrelWithAll(bearer.getUUID(), striker);
            Legions.defend(bearer, striker);
        }
        if (striker instanceof ServerPlayer bearer) Legions.quarrel(bearer.getUUID(), victim);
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
        Legions.fightOn(striker.owner, event.getEntity());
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
        // What the legion kills is the bearer's too, even when the bearer never touched it. Whoever struck last comes first.
        UUID legion = ShadowTies.legionBehind(event.getSource(), victim);
        ServerPlayer bearer = event.getSource().getEntity() instanceof ServerPlayer player ? player : legion != null ? Legions.bearer(legion)
            : victim.getKillCredit() instanceof ServerPlayer player ? player : null;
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

    /** A shadow only turns on the legion's foes. Friends never turn on a shadow, and peaceful creatures only on one that hurt them. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity hunter = event.getEntity(), target = event.getNewAboutToBeSetTarget();
        if (target == null || !Legions.awake() || hunter.level().isClientSide()) return;
        UUID legion = ShadowTies.bearerOf(hunter);
        if (legion != null) {
            if (!Legions.isFoe(legion, target)) event.setCanceled(true);
            return;
        }
        RaisedShadow prey = Legions.raised(target);
        if (prey != null && !Legions.isFoe(prey.owner, hunter) && (!(hunter instanceof Enemy) || ShadowTies.isFriend(prey.owner, hunter))) event.setCanceled(true);
    }

    /** The witch's bad potions and the warden's darkness are only for foes. */
    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (!Legions.awake() || event.getEntity().level().isClientSide() || event.getEffectInstance() == null
            || event.getEffectInstance().getEffect().value().getCategory() != MobEffectCategory.HARMFUL) return;
        Entity source = event.getEffectSource();
        UUID legion = source == null ? ShadowTies.actingOn(event.getEntity()) : ShadowTies.legionOf(source);
        if (legion != null && source != event.getEntity() && !Legions.isFoe(legion, event.getEntity())) event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    /** A blow that does no harm does not push either. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onKnockBack(LivingKnockBackEvent event) {
        UUID legion = event.getEntity().level().isClientSide() ? null : ShadowTies.actingOn(event.getEntity());
        if (legion != null && !Legions.isFoe(legion, event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLightning(EntityStruckByLightningEvent event) {
        if (!Legions.awake() || event.getEntity().level().isClientSide()) return;
        UUID legion = ShadowTies.legionOf(event.getLightning());
        if (legion != null && !Legions.isFoe(legion, event.getEntity())) event.setCanceled(true);
    }

    // The world stays as it is.

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGriefing(EntityMobGriefingEvent event) {
        if (Legions.awake() && (ShadowTies.legionOf(event.getEntity()) != null || event.getEntity() == null && ShadowTies.actingOn(null) != null)) event.setCanGrief(false);
    }

    @SubscribeEvent
    public static void onDestroyBlock(LivingDestroyBlockEvent event) {
        if (Legions.isShadow(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel().isClientSide() || !Legions.awake()) return;
        UUID source = ShadowTies.legionOf(event.getExplosion().getDirectSourceEntity());
        if (source == null) source = ShadowTies.legionOf(event.getExplosion().getIndirectSourceEntity());
        if (source == null && event.getExplosion().getDirectSourceEntity() == null) source = ShadowTies.actingOn(null);
        if (source == null) return;
        UUID legion = source;
        event.getAffectedBlocks().clear();
        event.getAffectedEntities().removeIf(entity -> !(entity instanceof LivingEntity) || !Legions.isFoe(legion, entity));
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

    /** What a crash left behind never comes back. A shadow brings nobody along, and shoots at nothing while it has no foe. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        Entity entity = event.getEntity();
        if (event.loadedFromDisk()) {
            if (entity instanceof Mob && entity.getPersistentData().contains(Legions.MARK) && !Legions.isShadow(entity)) event.setCanceled(true);
            return;
        }
        if (!Legions.awake() || entity instanceof Player || Legions.isShadow(entity)) return;
        UUID legion = ShadowTies.bringerOf(entity);
        if (legion == null) return;
        if (entity instanceof Mob ? !isLimb(entity) : entity instanceof Projectile && !Legions.hasFoes(legion)) event.setCanceled(true);
        else ShadowTies.made(entity, legion);
    }

    /** Long creatures are made of several, and each piece of the tail comes as somebody else. */
    private static boolean isLimb(Entity entity) {
        String name = entity.getClass().getSimpleName();
        return name.contains("Body") || name.contains("Part") || name.contains("Segment") || name.contains("Tail");
    }

    /** The turn of each one in the world, so that what is done without a name still has an author. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTurn(EntityTickEvent.Pre event) {
        if (Legions.awake() && !event.getEntity().level().isClientSide()) ShadowTies.startActing(event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTurnEnd(EntityTickEvent.Post event) {
        if (Legions.awake() && !event.getEntity().level().isClientSide()) ShadowTies.stopActing();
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
