package io.github.felipebfranco.soberania.bridge.compat;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.permissions.Action;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedcore.util.WorldHelper;

/**
 * "Deposit to" and "restock from" nearby containers reach into chests without opening them, so MineColonies never gets to say no.
 * Here it does: whoever may not open a colony's containers may not reach into them either. Only loaded when Sophisticated Core is there.
 */
public final class SophisticatedCompat {
    private SophisticatedCompat() {}

    public static void register() {
        WorldHelper.addAdditionalInteractionCheck(SophisticatedCompat::mayReach);
        WorldHelper.addAdditionalEntityInteractionCheck((player, entity) -> mayReach(player, entity.blockPosition()));
    }

    private static boolean mayReach(Player player, BlockPos pos) {
        // The server decides; the client only draws.
        if (player.level().isClientSide) return true;
        IColony colony = IMinecoloniesAPI.getInstance().getColonyManager().getColonyByPosFromWorld(player.level(), pos);
        return colony == null || colony.getPermissions().hasPermission(player, Action.OPEN_CONTAINER);
    }
}
