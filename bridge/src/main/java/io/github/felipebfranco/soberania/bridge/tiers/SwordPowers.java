package io.github.felipebfranco.soberania.bridge.tiers;

import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import io.github.felipebfranco.soberania.bridge.tiers.ToolRules.Blows;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** The powers of the swords. A blow the game does not let hurt never gets here, and what limits the harm of each blow, as bosses do, has its say after. */
public final class SwordPowers {
    private static final Map<UUID, Blows> BLOWS = new HashMap<>();

    private SwordPowers() {}

    /** Who strikes with the sword in hand, or null when this is no such blow or the one it hits is to be spared. */
    @Nullable
    private static ServerPlayer striker(DamageSource source, LivingEntity target) {
        if (!source.is(DamageTypeTags.IS_PLAYER_ATTACK) || !(source.getDirectEntity() instanceof ServerPlayer player) || TierContent.metalOf(player.getMainHandItem().getItem()) == null) return null;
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
        if (!ToolPower.HAMMER.in(sword)) return;
        boolean special = isSpecial(player);
        BLOWS.get(player.getUUID()).hurt();
        if (special) hurl(player, target);
    }

    private static void hurl(ServerPlayer player, LivingEntity target) {
        double strength = BridgeConfig.TOOLS.hammerThrow.get();
        if (strength > 0 && !Sides.isBoss(target)) {
            target.knockback(strength, player.getX() - target.getX(), player.getZ() - target.getZ());
            double up = ToolRules.shove(strength * 0.25, target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            if (up > 0) target.push(0, up, 0);
            target.hurtMarked = true;
        }
        ServerLevel level = player.serverLevel();
        level.playSound(null, target.blockPosition(), SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 0.8F, 0.8F);
        level.sendParticles(ParticleTypes.LAVA, target.getX(), target.getY(0.5), target.getZ(), 8, 0.3, 0.3, 0.3, 0);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        BLOWS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        BLOWS.clear();
    }
}
