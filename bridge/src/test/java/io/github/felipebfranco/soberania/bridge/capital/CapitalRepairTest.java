package io.github.felipebfranco.soberania.bridge.capital;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.fml.loading.LoadingModList;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.Configurator;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The repairs of a standing city lead to the drawing of today, every pair of doors opens as one, and every sign has words. No game running: changes with mod blocks are left out. */
public final class CapitalRepairTest {
    private static HolderLookup.Provider registries;
    private static int checks;

    public static void main(String[] args) throws Exception {
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        Configurator.setAllLevels("", Level.ERROR);
        theLastRepairEndsInTodaysCity();
        onlyWhatNobodyTouchedIsSwapped();
        leavesFindEachOther();
        everyPairOfTheCityIsAPair();
        signsHaveWords();
        System.out.println("Conserto, portas e letreiros: " + checks + " verificações, todas certas.");
    }

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }

    private static void theLastRepairEndsInTodaysCity() throws Exception {
        CapitalPlan plan = CapitalPlan.load(registries);
        BlockPos size = new BlockPos(plan.width, plan.height, plan.length);
        Set<BlockPos> places = new HashSet<>();
        for (List<CapitalSwaps.Swap> group : CapitalSwaps.read(CapitalSwaps.LATEST, size, registries)) {
            for (CapitalSwaps.Swap swap : group) {
                check(places.add(swap.pos()), "twice at " + swap.pos());
                check(swap.from() != swap.to(), "nothing to do at " + swap.pos());
                check(plan.state(swap.pos().getX(), swap.pos().getY(), swap.pos().getZ()) == swap.to(), "the plan has something else at " + swap.pos());
            }
        }
        check(places.size() > 40, "only " + places.size() + " changes read");
        check(CapitalSwaps.read(1, new BlockPos(257, 1, 257), registries).isEmpty(), "older cities are not touched");
        check(CapitalSwaps.read(1, null, registries).isEmpty(), "nor one of unknown size");
    }

    private static BlockState door(Direction facing, DoorHingeSide hinge) {
        return Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, facing).setValue(DoorBlock.HINGE, hinge);
    }

    private static void onlyWhatNobodyTouchedIsSwapped() {
        BlockState given = door(Direction.NORTH, DoorHingeSide.RIGHT);
        check(CapitalSwaps.isStill(given.setValue(DoorBlock.OPEN, true), given), "left open by somebody, it is still the same door");
        check(!CapitalSwaps.isStill(door(Direction.NORTH, DoorHingeSide.LEFT), given), "another hinge is another door");
        check(!CapitalSwaps.isStill(Blocks.OAK_DOOR.defaultBlockState(), given), "another wood");
        check(!CapitalSwaps.isStill(Blocks.TORCH.defaultBlockState(), Blocks.AIR.defaultBlockState()), "somebody's torch stays");
    }

    private static BlockGetter world(Map<BlockPos, BlockState> blocks) {
        return new BlockGetter() {
            @Override
            public BlockEntity getBlockEntity(BlockPos pos) {
                return null;
            }

            @Override
            public BlockState getBlockState(BlockPos pos) {
                return blocks.getOrDefault(pos.immutable(), Blocks.AIR.defaultBlockState());
            }

            @Override
            public FluidState getFluidState(BlockPos pos) {
                return getBlockState(pos).getFluidState();
            }

            @Override
            public int getHeight() {
                return 384;
            }

            @Override
            public int getMinBuildHeight() {
                return -64;
            }
        };
    }

    private static void leavesFindEachOther() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos left = new BlockPos(5, 5, 5);
            BlockPos right = left.relative(facing.getClockWise());
            Map<BlockPos, BlockState> blocks = new HashMap<>();
            blocks.put(left, door(facing, DoorHingeSide.LEFT));
            blocks.put(right, door(facing, DoorHingeSide.RIGHT));
            check(right.equals(DoorPairs.mate(world(blocks), left, blocks.get(left))), "from the left, facing " + facing);
            check(left.equals(DoorPairs.mate(world(blocks), right, blocks.get(right))), "from the right, facing " + facing);
            blocks.put(right, door(facing, DoorHingeSide.LEFT));
            check(DoorPairs.mate(world(blocks), left, blocks.get(left)) == null, "two rooms side by side are not a pair");
            blocks.put(right, door(facing.getOpposite(), DoorHingeSide.LEFT));
            check(DoorPairs.mate(world(blocks), left, blocks.get(left)) == null, "nor two doors back to back");
            blocks.put(right, door(facing, DoorHingeSide.RIGHT).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            check(DoorPairs.mate(world(blocks), left, blocks.get(left)) == null, "nor doors on different steps");
        }
    }

    private static void everyPairOfTheCityIsAPair() throws Exception {
        CapitalPlan plan = CapitalPlan.load(registries);
        Map<BlockPos, BlockState> doors = new HashMap<>();
        for (int y = 0; y < plan.height; y++) for (int z = 0; z < plan.length; z++) for (int x = 0; x < plan.width; x++) {
            BlockState state = plan.state(x, y, z);
            if (state.getBlock() instanceof DoorBlock) doors.put(new BlockPos(x, y, z), state);
        }
        BlockGetter city = world(doors);
        int pairs = 0;
        for (Map.Entry<BlockPos, BlockState> door : doors.entrySet()) {
            check(((DoorBlock) door.getValue().getBlock()).type().canOpenByHand(), "opens by hand: " + door.getKey());
            Direction facing = door.getValue().getValue(DoorBlock.FACING);
            boolean beside = doors.containsKey(door.getKey().relative(facing.getClockWise())) || doors.containsKey(door.getKey().relative(facing.getCounterClockWise()));
            check(beside == (DoorPairs.mate(city, door.getKey(), door.getValue()) != null), "crooked pair at " + door.getKey());
            if (beside) pairs++;
        }
        check(pairs >= 7 * 4, "pairs of common doors: " + pairs / 4);
    }

    private static void signsHaveWords() throws Exception {
        check(CapitalSigns.all().size() > 40, "signs were read");
        for (String language : List.of("pt_br", "en_us")) {
            JsonObject words;
            try (var in = CapitalRepairTest.class.getResourceAsStream("/assets/soberania_bridge/lang/" + language + ".json")) {
                words = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            }
            for (CapitalSigns.Sign sign : CapitalSigns.all()) check(words.has(sign.title()) && words.has(sign.line()), sign.id() + " in " + language);
        }
    }
}
