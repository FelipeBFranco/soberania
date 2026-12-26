package io.github.felipebfranco.soberania.bridge.compat;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.permissions.Action;
import dev.architectury.event.CompoundEventResult;
import dev.ftb.mods.ftbchunks.api.ClaimResult;
import dev.ftb.mods.ftbchunks.api.ClaimedChunk;
import dev.ftb.mods.ftbchunks.api.event.ClaimedChunkEvent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/**
 * A colony's land belongs to its people. MineColonies already keeps strangers from building and breaking there;
 * this keeps them from claiming its chunks with FTB Chunks, which would lock the colony out of its own ground.
 */
public final class ColonyLand {
    private ColonyLand() {}

    public static void register() {
        ClaimedChunkEvent.BEFORE_CLAIM.register(ColonyLand::beforeClaim);
    }

    private static CompoundEventResult<ClaimResult> beforeClaim(CommandSourceStack source, ClaimedChunk chunk) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return CompoundEventResult.pass();
        BlockPos middle = new BlockPos(chunk.getPos().x() * 16 + 8, 64, chunk.getPos().z() * 16 + 8);
        IColony colony = IMinecoloniesAPI.getInstance().getColonyManager().getColonyByPosFromDim(chunk.getPos().dimension(), middle);
        if (colony == null || colony.getPermissions().hasPermission(player, Action.PLACE_BLOCKS)) return CompoundEventResult.pass();
        return CompoundEventResult.interruptFalse(ClaimResult.customProblem("soberania.terra_de_colonia"));
    }
}
