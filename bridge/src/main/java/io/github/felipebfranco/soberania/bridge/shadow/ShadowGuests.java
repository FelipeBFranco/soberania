package io.github.felipebfranco.soberania.bridge.shadow;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.permissions.IPermissions;
import com.minecolonies.api.colony.permissions.Rank;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** The people of colonies that know the bearer: a stray blow does not set the shadows on them. */
final class ShadowGuests {
    private ShadowGuests() {}

    static boolean isNeighbour(@Nullable ServerPlayer bearer, LivingEntity other) {
        if (bearer == null || !(other instanceof AbstractEntityCitizen citizen)) return false;
        IColony colony = citizen.getCitizenColonyHandler() == null ? null : citizen.getCitizenColonyHandler().getColonyOrRegister();
        if (colony == null) return false;
        IPermissions permissions = colony.getPermissions();
        if (!permissions.getPlayers().containsKey(bearer.getUUID())) return false;
        Rank rank = permissions.getRank(bearer.getUUID());
        return rank != null && !rank.isHostile();
    }
}
