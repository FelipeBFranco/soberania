package io.github.felipebfranco.soberania.companheiros.temple;

import io.github.felipebfranco.soberania.companheiros.SoberaniaCompanheiros;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

/** The game never wakes water that is born inside a structure. The temple's falls are the way up from the islands below, so they have to run. */
public final class TempleWater {
    private static final ResourceLocation TEMPLE = ResourceLocation.fromNamespaceAndPath(SoberaniaCompanheiros.MOD_ID, "templo_do_okami");
    private static final int DELAY = 20;

    private TempleWater() {}

    @SubscribeEvent
    public static void onChunk(ChunkEvent.Load event) {
        if (!event.isNewChunk() || !(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk) || chunk.getAllReferences().isEmpty()) return;
        Structure temple = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(TEMPLE);
        if (temple == null || chunk.getReferencesForStructure(temple).isEmpty()) return;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int index = 0; index < chunk.getSectionsCount(); index++) {
            LevelChunkSection section = chunk.getSection(index);
            if (section.hasOnlyAir() || !section.maybeHas(state -> state.getFluidState().is(Fluids.WATER))) continue;
            int floor = level.getSectionYFromSectionIndex(index) << 4;
            for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
                FluidState fluid = section.getFluidState(x, y, z);
                if (!fluid.is(Fluids.WATER)) continue;
                pos.set(chunk.getPos().getMinBlockX() + x, floor + y, chunk.getPos().getMinBlockZ() + z);
                level.scheduleTick(pos.immutable(), fluid.getType(), DELAY);
            }
        }
    }
}
