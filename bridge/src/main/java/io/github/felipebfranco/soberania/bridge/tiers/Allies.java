package io.github.felipebfranco.soberania.bridge.tiers;

import com.minecolonies.api.entity.citizen.AbstractCivilianEntity;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import io.github.felipebfranco.soberania.bridge.shadow.Ties;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;

/** Whom the powers of the kingdom's metals may touch. */
public final class Allies {
    private Allies() {}

    /** Never hurt nor pushed by a power: friends and what is theirs, villagers, colonists and the people of the capital. */
    public static boolean spares(ServerPlayer player, Entity other) {
        return other == player || other instanceof AbstractVillager || other instanceof AbstractCivilianEntity || other instanceof SoberaniaNpc || player.isAlliedTo(other) || Ties.isFriend(player.getUUID(), other);
    }

    /** What a power that hits an area takes for an enemy: monsters, whoever is after the player, and players the game lets fight. Cattle and passers-by are left alone. */
    public static boolean isFoe(ServerPlayer player, LivingEntity other) {
        if (!other.isAlive() || spares(player, other)) return false;
        return other instanceof Enemy || other instanceof Mob mob && mob.getTarget() == player || other instanceof Player rival && !rival.isSpectator() && !rival.isCreative() && player.canHarmPlayer(rival);
    }
}
