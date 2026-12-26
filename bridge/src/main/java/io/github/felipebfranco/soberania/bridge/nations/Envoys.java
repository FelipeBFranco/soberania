package io.github.felipebfranco.soberania.bridge.nations;

import com.minecolonies.api.colony.IColony;
import io.github.felipebfranco.soberania.bridge.SoberaniaContent;
import io.github.felipebfranco.soberania.bridge.nations.core.Nation;
import io.github.felipebfranco.soberania.bridge.nations.core.Proposal;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The people other nations keep at a colony's Town Hall: one with a proposal, and one for each treaty.
 * They only exist while the place is loaded; what they stand for is in {@link NationData}.
 */
final class Envoys {
    static final ResourceLocation ENVOY = ResourceLocation.fromNamespaceAndPath("soberania", "emissario");
    private static final int SEARCH = 48;
    private static final int NEAREST_SPOT = 4;
    private static final int FARTHEST_SPOT = 12;

    private Envoys() {}

    static void keep(MinecraftServer server, NationData data) {
        for (Nation nation : List.copyOf(data.world.nations.values())) {
            if (!nation.isPlayer()) continue;
            IColony colony = Nations.colony(nation);
            if (colony == null || !(colony.getWorld() instanceof ServerLevel level)) continue;
            BlockPos hall = home(colony);
            if (!level.isPositionEntityTicking(hall)) continue;
            keep(level, data, nation, colony, hall);
            Caravans.keep(level, data, nation, hall);
        }
    }

    private static BlockPos home(IColony colony) {
        var buildings = colony.getServerBuildingManager();
        return buildings.hasTownHall() ? buildings.getTownHall().getPosition() : colony.getCenter();
    }

    private static void keep(ServerLevel level, NationData data, Nation nation, IColony colony, BlockPos hall) {
        Proposal proposal = data.diplomacy.proposals.get(nation.id);
        Set<Integer> expected = new HashSet<>();
        for (Nation partner : data.diplomacy.partners(nation)) expected.add(partner.id);
        if (proposal != null) expected.add(proposal.nation());
        for (SoberaniaNpc npc : level.getEntitiesOfClass(SoberaniaNpc.class, new AABB(hall).inflate(SEARCH), n -> n.host() == nation.id && n.npcId().equals(ENVOY))) {
            // Also catches a second one, should it ever happen.
            if (!expected.remove(npc.nation())) npc.discard();
        }
        for (int from : expected) {
            Nation home = data.world.nations.get(from);
            BlockPos spot = home == null ? null : spot(level, hall);
            if (spot == null) continue;
            SoberaniaNpc npc = SoberaniaContent.NPC.get().create(level);
            if (npc == null) continue;
            npc.represent(ENVOY, home.id, nation.id, "Emissário de " + home.name);
            npc.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.random.nextFloat() * 360, 0);
            npc.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            level.addFreshEntity(npc);
            if (proposal != null && proposal.nation() == from) {
                Nations.tellColony(colony, "Um emissário de " + home.name + " chegou à Prefeitura de " + nation.name + " e quer falar com quem governa.");
            }
        }
    }

    /** Somewhere to stand in the open, as close to the hall as possible. */
    static @Nullable BlockPos spot(ServerLevel level, BlockPos hall) {
        for (int radius = NEAREST_SPOT; radius <= FARTHEST_SPOT; radius++) {
            for (int step = 0; step < 16; step++) {
                double angle = Math.PI * 2 * step / 16;
                BlockPos column = hall.offset((int) Math.round(Math.cos(angle) * radius), 0, (int) Math.round(Math.sin(angle) * radius));
                BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
                if (Math.abs(pos.getY() - hall.getY()) > 5 || !level.getFluidState(pos.below()).isEmpty()
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) continue;
                if (level.noCollision(new AABB(pos)) && level.noCollision(new AABB(pos.above()))
                    && level.getEntitiesOfClass(SoberaniaNpc.class, new AABB(pos).inflate(1)).isEmpty()) return pos;
            }
        }
        return null;
    }
}
