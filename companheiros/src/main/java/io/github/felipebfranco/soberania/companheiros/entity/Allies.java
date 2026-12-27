package io.github.felipebfranco.soberania.companheiros.entity;

import io.github.felipebfranco.soberania.companheiros.compat.TeamsCompat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Who a guardian must never hurt. */
public final class Allies {
    private static final boolean TEAMS = ModList.get().isLoaded("ftbteams");

    private Allies() {}

    /** The owner, their team and everybody's animals among them; also players the owner is not allowed to fight. */
    public static boolean isFriend(@Nullable UUID ownerId, @Nullable LivingEntity owner, Entity target) {
        if (ownerId == null) return false;
        if (sameSide(ownerId, target.getUUID())) return true;
        if (target instanceof OwnableEntity pet && pet.getOwnerUUID() != null && sameSide(ownerId, pet.getOwnerUUID())) return true;
        if (owner != null && owner.isAlliedTo(target)) return true;
        return target instanceof Player player && (!(owner instanceof Player master) || !master.canHarmPlayer(player));
    }

    private static boolean sameSide(UUID owner, UUID other) {
        return owner.equals(other) || TEAMS && TeamsCompat.sameTeam(owner, other);
    }
}
