package io.github.felipebfranco.soberania.bridge.tiers;

import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import io.github.felipebfranco.soberania.bridge.capital.barrier.BarrierJudge;
import io.github.felipebfranco.soberania.bridge.capital.barrier.Masters;
import io.github.felipebfranco.soberania.bridge.compat.TeamCompat;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import io.github.felipebfranco.soberania.bridge.shadow.Legions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.Tags;

import java.util.List;

/** Who the powers of the kingdom's metals, armor and tools, may hurt, and who they help. When in doubt, nobody is hurt. */
public final class Sides {
    /** A player only becomes a foe by striking first, and for this many ticks: the game itself remembers no longer. */
    private static final int GRUDGE = 100;

    private Sides() {}

    /** The player, the allies, and whatever belongs to any of them. */
    public static boolean isFriend(ServerPlayer player, Entity other) {
        return other == player || Legions.isFriend(player.getUUID(), other);
    }

    /** Friends, and the people of the kingdom: no power answers them, not even when they strike. */
    public static boolean isSpared(ServerPlayer player, Entity other) {
        return other instanceof SoberaniaNpc || other instanceof AbstractEntityCitizen || other instanceof AbstractVillager || isFriend(player, other);
    }

    /** What a power that hits everything around may hurt. */
    public static boolean isFoe(ServerPlayer player, Entity entity) {
        if (!(entity instanceof LivingEntity body) || body instanceof ArmorStand || !body.isAlive()) return false;
        LivingEntity other = BarrierJudge.whole(body);
        if (other == player || other.isSpectator()) return false;
        if (other instanceof Player rival) return player.getLastHurtByMob() == rival && player.tickCount - player.getLastHurtByMobTimestamp() < GRUDGE
            && player.canHarmPlayer(rival) && TeamCompat.bond(player.getUUID(), rival.getUUID()) == TeamCompat.Bond.NONE;
        if (other instanceof AbstractGolem || isSpared(player, other)) return false;
        LivingEntity target = other instanceof Mob mob ? mob.getTarget() : null;
        boolean hunts = target != null && isFriend(player, target);
        if (!hunts && (!BarrierJudge.isHostileByNature(other) || other instanceof NeutralMob)) return false;
        // Last, for it is the one that costs the most: tamed, named, summoned or raised by anybody.
        return !Masters.leadToPlayer(other);
    }

    public static List<LivingEntity> foesAround(ServerPlayer player, AABB area) {
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, area, other -> isFoe(player, other));
    }

    /** Bosses are not thrown, held or bent. */
    public static boolean isBoss(LivingEntity body) {
        LivingEntity other = BarrierJudge.whole(body);
        return other.getType().is(Tags.EntityTypes.BOSSES) || !other.canUsePortal(true) || other.getMaxHealth() >= ArmorConfig.BOSS_LIFE.get();
    }
}
