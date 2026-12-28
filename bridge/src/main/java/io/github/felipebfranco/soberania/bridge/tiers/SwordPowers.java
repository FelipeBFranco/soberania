package io.github.felipebfranco.soberania.bridge.tiers;

import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import io.github.felipebfranco.soberania.bridge.tiers.ToolRules.Blows;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** The powers of the swords. A blow the game does not let hurt never gets here, and what limits the harm of each blow, as bosses do, has its say after. */
public final class SwordPowers {
    private static final Map<UUID, Blows> BLOWS = new HashMap<>();

    /** Less than this and the swing was only a wave of the arm. */
    private static final float CHARGED = 0.9F;
    /** The last tick each one clicked on a block or on somebody: that swing is not a blow at nothing. */
    private static final Map<UUID, Long> BUSY = new HashMap<>();

    private SwordPowers() {}

    /** Who strikes with the sword in hand, or null when this is no such blow or the one it hits is to be spared. */
    @Nullable
    private static ServerPlayer striker(DamageSource source, LivingEntity target) {
        // The blows of a power, of these or of the armor, call no other power.
        if (ArmorPowers.isOwnBlow() || !source.is(DamageTypeTags.IS_PLAYER_ATTACK) || !(source.getDirectEntity() instanceof ServerPlayer player) || TierContent.metalOf(player.getMainHandItem().getItem()) == null) return null;
        return isSpared(player, target) ? null : player;
    }

    /** Friends and what is theirs, villagers, colonists and the people of the capital take the plain blow, if the game allows it, and nothing more. */
    private static boolean isSpared(ServerPlayer player, LivingEntity target) {
        return target instanceof AbstractVillager || target instanceof AbstractEntityCitizen || target instanceof SoberaniaNpc || Sides.isFriend(player, target);
    }

    private static boolean isSpecial(ServerPlayer player) {
        return BLOWS.computeIfAbsent(player.getUUID(), id -> new Blows()).isSpecial(player.level().getGameTime(), BridgeConfig.TOOLS.everyBlows.get());
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        ServerPlayer player = striker(event.getSource(), event.getEntity());
        if (player == null || !ToolPower.HAMMER.in(player.getMainHandItem()) || !isSpecial(player)) return;
        event.setAmount(event.getAmount() * BridgeConfig.TOOLS.hammerDamage.get().floatValue());
        float kept = 1 - BridgeConfig.TOOLS.hammerPierce.get().floatValue();
        event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, reduction) -> reduction * kept);
    }

    @SubscribeEvent
    public static void onDamageDone(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        ServerPlayer player = striker(event.getSource(), target);
        if (player == null || event.getNewDamage() <= 0) return;
        ItemStack sword = player.getMainHandItem();
        if (ToolPower.FIRE.in(sword)) target.igniteForSeconds(BridgeConfig.TOOLS.fireSeconds.get());
        // The one aimed at is hit first, and only it calls the crystals and the sword of light. Whoever is held is not hurled as well.
        boolean special = isSpecial(player), first = BLOWS.get(player.getUUID()).hurt();
        boolean held = special && first && ToolPower.PRISON.in(sword) && target.isAlive() && !Sides.isBoss(target);
        if (held) MetalEffect.hold(target, (int) (BridgeConfig.TOOLS.prisonSeconds.get() * 20));
        if (special && ToolPower.HAMMER.in(sword)) crush(player, target, !held);
        if (held) player.level().playSound(null, target.blockPosition(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 1.5F, 0.7F);
        if (special && first && ToolPower.JUDGEMENT.in(sword)) MetalEffect.judge(player, target);
        if (first && ToolPower.SHARDS.in(sword)) shards(player, target, event.getNewDamage());
    }

    private static void shards(ServerPlayer player, LivingEntity target, float damage) {
        double radius = BridgeConfig.TOOLS.shardRadius.get();
        int left = BridgeConfig.TOOLS.shardMost.get();
        for (LivingEntity foe : Sides.foesAround(player, target.getBoundingBox().inflate(radius))) {
            if (foe == target || !ArmorPowers.strike(player, foe, player.damageSources().playerAttack(player), damage * BridgeConfig.TOOLS.shardDamage.get().floatValue())) continue;
            burst(player.serverLevel(), foe, 4);
            if (--left == 0) break;
        }
        burst(player.serverLevel(), target, 8);
    }

    private static void burst(ServerLevel level, LivingEntity from, int pieces) {
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.AMETHYST_SHARD)), from.getX(), from.getY(0.6), from.getZ(), pieces, 0.2, 0.2, 0.2, 0.2);
    }

    private static void crush(ServerPlayer player, LivingEntity target, boolean hurl) {
        double strength = BridgeConfig.TOOLS.hammerThrow.get();
        if (hurl && strength > 0 && !Sides.isBoss(target)) {
            target.knockback(strength, player.getX() - target.getX(), player.getZ() - target.getZ());
            double up = ToolRules.shove(strength * 0.25, target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            if (up > 0) target.push(0, up, 0);
            target.hurtMarked = true;
        }
        ServerLevel level = player.serverLevel();
        level.playSound(null, target.blockPosition(), SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 0.8F, 0.8F);
        level.sendParticles(ParticleTypes.LAVA, target.getX(), target.getY(0.5), target.getZ(), 8, 0.3, 0.3, 0.3, 0);
    }

    // --- the slash of light ---

    /** The game counts the charge anew right after this, so holding the button does not shoot. A blow that found somebody has already spent it. */
    static void swung(ItemStack sword, LivingEntity entity, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !(entity instanceof ServerPlayer player) || player.isSpectator() || !ToolPower.SLASH.in(sword)) return;
        if (player.getAttackStrengthScale(0.5F) < CHARGED || player.level().getGameTime() - BUSY.getOrDefault(player.getUUID(), -10L) <= 1) return;
        MetalEffect.slash(player);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1, 1.5F);
    }

    private static void busy(PlayerInteractEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && ToolPower.SLASH.in(player.getMainHandItem())) BUSY.put(player.getUUID(), player.level().getGameTime());
    }

    @SubscribeEvent
    public static void onDig(PlayerInteractEvent.LeftClickBlock event) {
        busy(event);
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        busy(event);
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        busy(event);
    }

    @SubscribeEvent
    public static void onUseEntity(PlayerInteractEvent.EntityInteract event) {
        busy(event);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        BLOWS.remove(event.getEntity().getUUID());
        BUSY.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        BLOWS.clear();
        BUSY.clear();
    }
}
