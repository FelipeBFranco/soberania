package io.github.felipebfranco.soberania.bridge.adaptability;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.compat.AdaptabilityWatch;
import io.github.felipebfranco.soberania.bridge.compat.Adaptation;
import io.github.felipebfranco.soberania.bridge.mission.Feats;
import io.github.felipebfranco.soberania.bridge.network.SurroundingsPayload;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The bearer of Adaptability gets used to where it is: the wheel turns while it swims, burns, freezes, gets stuck, or falls out of the
 * world, and once it knows the place, the place no longer gets in the way. Speeds go through attributes, which the game already sends to
 * the player's computer; the rest is a handful of yes or no that both sides ask here, so that they always agree on where the player is.
 */
public final class Surroundings {
    /** How often a bearer is looked at. Only the void is watched on every tick. */
    private static final int LOOK_TICKS = 10;
    private static final int WATER_LESSON = 60, LAVA_LESSON = 10, COLD_LESSON = 20, STUCK_LESSON = 20, DARK_LESSON = 60;
    /** Light under which a place is dark. The night under the open sky never gets this low. */
    private static final int DARK_LIGHT = 3;
    /** Night vision blinks in its last ten seconds, so it is renewed before and taken away on leaving the dark. */
    private static final int SIGHT_TICKS = 600, SIGHT_RENEW = 300;
    /** Looks in a row in the light before the sight goes away: a torch passed by is not leaving the dark. */
    private static final int LIGHT_LOOKS = 6;

    private static final ResourceLocation MODIFIER = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "adaptado_ao_ambiente");
    /** What each turn in the water adds. After the last: as fast as with a dolphin beside, and mining as if on land. */
    private static final double SWIM = 0.25, WADE = 0.25, DIG = 0.2;

    /** Only those with the skill turned on. */
    private static final Map<UUID, Bearer> BEARERS = new HashMap<>();
    /** On a player's own computer: what the server said that player is adapted to. */
    private static volatile int mine;

    private static final class Bearer {
        final ServerPlayer player;
        final VoidFlight flight = new VoidFlight();
        int places = -1;
        int waterTurns = -1;
        int stuckAt = Integer.MIN_VALUE / 2;
        int looksInLight;

        Bearer(ServerPlayer player) {
            this.player = player;
        }
    }

    private Surroundings() {}

    /** Only called when the mod of the skill is there. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(Surroundings::onServerTick);
        NeoForge.EVENT_BUS.addListener(Surroundings::onBreathe);
        NeoForge.EVENT_BUS.addListener(Surroundings::onFall);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> BEARERS.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> BEARERS.clear());
    }

    public static boolean isEnabled(Place place) {
        return BridgeConfig.ADAPTATION.get() && !BridgeConfig.PLACES_OFF.get().contains(place.key());
    }

    /** Asked by the game's own code, on both sides, and mostly about someone who is not adapted to anything. */
    public static boolean isAdapted(Entity entity, Place place) {
        if (!(entity instanceof Player player)) return false;
        if (player.level().isClientSide()) return (mine & place.bit()) != 0 && player.isLocalPlayer();
        if (BEARERS.isEmpty()) return false;
        Bearer bearer = BEARERS.get(player.getUUID());
        return bearer != null && bearer.player == player && bearer.places > 0 && (bearer.places & place.bit()) != 0;
    }

    /** Webs, thorns, powder snow. Returns true if it must not hold the player. */
    public static boolean slipsThrough(Entity entity, BlockState state) {
        if (!(entity instanceof Player)) return false;
        if (state.is(Blocks.POWDER_SNOW)) return isAdapted(entity, Place.COLD);
        if (isAdapted(entity, Place.STUCK)) return true;
        if (entity instanceof ServerPlayer player && !BEARERS.isEmpty()) {
            Bearer bearer = BEARERS.get(player.getUUID());
            if (bearer != null) bearer.stuckAt = player.server.getTickCount();
        }
        return false;
    }

    /** While holding the jump, off the ground: lava lets go of who is adapted, so it has to be climbed. */
    public static double climbInLava(double speed) {
        return Math.max(speed, 0.2);
    }

    /** On the player's own computer. */
    public static void onClientTold(int places) {
        mine = places;
    }

    public static boolean isSafeFromVoid(ServerPlayer player) {
        Bearer bearer = BEARERS.get(player.getUUID());
        return bearer != null && bearer.player == player && isEnabled(Place.VOID) && VoidFlight.isBelow(player) && bearer.flight.hasTime();
    }

    /** Something was just learned: the gift comes in the same tick. */
    public static void onLearned(ServerPlayer player) {
        Bearer bearer = BEARERS.get(player.getUUID());
        if (bearer != null && bearer.player == player) update(bearer);
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        int now = event.getServer().getTickCount();
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if ((now + player.getId()) % LOOK_TICKS == 0) look(player, now);
            Bearer bearer = BEARERS.isEmpty() ? null : BEARERS.get(player.getUUID());
            if (bearer != null && bearer.player == player && isEnabled(Place.VOID)) bearer.flight.tick(player);
        }
    }

    private static void look(ServerPlayer player, int now) {
        Bearer bearer = BEARERS.get(player.getUUID());
        boolean on = player.isAlive() && BridgeConfig.ADAPTATION.get() && AdaptabilityWatch.isOn(player);
        if (!on) {
            if (bearer != null) letGo(player, bearer);
            return;
        }
        // After death or the way back from the End, the same player has a new body.
        if (bearer == null || bearer.player != player) BEARERS.put(player.getUUID(), bearer = new Bearer(player));
        update(bearer);
        if (player.isSpectator() || player.getAbilities().invulnerable) return;

        if (isEnabled(Place.WATER) && player.isInWater() && (player.isSwimming() || player.isEyeInFluid(FluidTags.WATER))) Adaptation.feel(player, Place.WATER, 1, WATER_LESSON);
        if (isEnabled(Place.LAVA) && player.isInLava()) Adaptation.feel(player, Place.LAVA, 1, LAVA_LESSON);
        if (isEnabled(Place.COLD) && player.isInPowderSnow) Adaptation.feel(player, Place.COLD, 1, COLD_LESSON);
        if (isEnabled(Place.STUCK) && now - bearer.stuckAt <= LOOK_TICKS) Adaptation.feel(player, Place.STUCK, 1, STUCK_LESSON);
        if (isEnabled(Place.DARK)) seeInTheDark(player, bearer);
    }

    /** The skill was turned off or lost: what it gives goes with it, what it learned stays for when it comes back. */
    private static void letGo(ServerPlayer player, Bearer bearer) {
        BEARERS.remove(player.getUUID());
        bearer.flight.stop(player);
        water(player, 0);
        if (bearer.places > 0 && (bearer.places & Place.DARK.bit()) != 0) dropSight(player);
        if (bearer.places > 0) player.connection.send(new SurroundingsPayload(0));
    }

    private static void update(Bearer bearer) {
        int places = 0, enabled = 0;
        for (Place place : Place.values()) {
            if (!isEnabled(place)) continue;
            enabled |= place.bit();
            if (Adaptation.knows(bearer.player, place)) places |= place.bit();
        }
        if (places != bearer.places) {
            boolean burnsNoMore = (places & Place.LAVA.bit()) != 0;
            if (burnsNoMore) bearer.player.clearFire();
            bearer.places = places;
            bearer.player.connection.send(new SurroundingsPayload(places));
            modify(bearer.player, Attributes.MOVEMENT_EFFICIENCY, (places & Place.STUCK.bit()) != 0 ? 1 : 0);
            Feats.adapted(bearer.player, places, enabled);
        }
        int turns = isEnabled(Place.WATER) ? Adaptation.waterTurns(bearer.player) : 0;
        if (turns != bearer.waterTurns) {
            bearer.waterTurns = turns;
            water(bearer.player, turns);
        }
    }

    private static void water(ServerPlayer player, int turns) {
        modify(player, NeoForgeMod.SWIM_SPEED, SWIM * turns);
        modify(player, Attributes.WATER_MOVEMENT_EFFICIENCY, WADE * turns);
        modify(player, Attributes.SUBMERGED_MINING_SPEED, DIG * turns);
    }

    /** Not saved with the player: it is counted again from what was learned. */
    static void modify(ServerPlayer player, Holder<Attribute> attribute, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        if (amount == 0) instance.removeModifier(MODIFIER);
        else instance.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_VALUE));
    }

    private static void seeInTheDark(ServerPlayer player, Bearer bearer) {
        boolean dark = player.level().getMaxLocalRawBrightness(player.blockPosition().above()) < DARK_LIGHT;
        if (!Adaptation.knows(player, Place.DARK)) {
            if (dark && !player.hasEffect(MobEffects.NIGHT_VISION)) Adaptation.feel(player, Place.DARK, 1, DARK_LESSON);
            return;
        }
        MobEffectInstance sight = player.getEffect(MobEffects.NIGHT_VISION);
        if (dark) {
            bearer.looksInLight = 0;
            if (sight == null || isOurs(sight) && sight.getDuration() < SIGHT_RENEW) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, SIGHT_TICKS, 0, true, false, false));
            }
        } else if (++bearer.looksInLight >= LIGHT_LOOKS || sight != null && sight.getDuration() < SIGHT_RENEW) {
            dropSight(player);
        }
    }

    private static void dropSight(ServerPlayer player) {
        if (isOurs(player.getEffect(MobEffects.NIGHT_VISION))) player.removeEffect(MobEffects.NIGHT_VISION);
    }

    /** A potion shows itself, and lasts longer. */
    private static boolean isOurs(@Nullable MobEffectInstance sight) {
        return sight != null && sight.isAmbient() && !sight.isVisible() && !sight.showIcon() && sight.getDuration() <= SIGHT_TICKS;
    }

    /** On both sides, or the bubbles on the screen would go down and up. */
    private static void onBreathe(LivingBreatheEvent event) {
        LivingEntity entity = event.getEntity();
        if (!event.canBreathe() && entity.isEyeInFluid(FluidTags.WATER) && isAdapted(entity, Place.NO_AIR)) event.setCanBreathe(true);
    }

    /** Whoever flew out of the void until the time ran out does not die of the fall that follows. */
    private static void onFall(LivingFallEvent event) {
        if (BEARERS.isEmpty() || !(event.getEntity() instanceof ServerPlayer player)) return;
        Bearer bearer = BEARERS.get(player.getUUID());
        if (bearer != null && bearer.player == player && bearer.flight.landsSoftly()) event.setDamageMultiplier(0);
    }

    /** For testing. */
    static String describeFlight(ServerPlayer player) {
        Bearer bearer = BEARERS.get(player.getUUID());
        return bearer == null ? "sem a habilidade ligada" : bearer.flight.describe();
    }
}
