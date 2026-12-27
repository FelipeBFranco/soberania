package io.github.felipebfranco.soberania.bridge.capital;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.neoforged.fml.loading.LoadingModList;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.Configurator;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Each world keeps its own city, and nobody in a city is ever brought twice. No game running: mod blocks are read as air. */
public final class CapitalPlanTest {
    private static HolderLookup.Provider registries;
    private static int checks;

    public static void main(String[] args) throws Exception {
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        // Every mod block of the plans would be one more warning here.
        Configurator.setAllLevels("", Level.ERROR);
        newCityHasGuardsWithTheirOwnKeys();
        olderWorldsKeepTheirCityAndGetNoGuards();
        System.out.println("Capital: " + checks + " verificações, todas certas.");
    }

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }

    private static List<CapitalPlan.NpcSpot> guards(CapitalPlan plan) {
        return plan.npcs.stream().filter(spot -> spot.id().equals("guarda_imperial")).toList();
    }

    private static void newCityHasGuardsWithTheirOwnKeys() throws IOException {
        CapitalPlan plan = CapitalPlan.load(registries);
        List<CapitalPlan.NpcSpot> guards = guards(plan);
        check(guards.size() == 24, "24 guards, not " + guards.size());
        check(guards.stream().allMatch(guard -> guard.yaw() != null), "every guard faces some way");
        Set<String> keys = new HashSet<>();
        for (CapitalPlan.NpcSpot spot : plan.npcs) check(keys.add(spot.key()), "twice: " + spot.key());
        check(keys.containsAll(List.of("rei", "capitao", "engenheiro", "mago_da_corte", "cambista")), "the others keep their ids");
        // Read again, as on every start: the same people, so nobody new comes.
        check(CapitalPlan.load(registries, new BlockPos(plan.width, plan.height, plan.length)).npcs.stream().allMatch(spot -> keys.contains(spot.key())), "the same people after a restart");
    }

    private static void olderWorldsKeepTheirCityAndGetNoGuards() throws IOException {
        for (int side : new int[]{160, 257}) {
            CapitalPlan plan = CapitalPlan.load(registries, new BlockPos(side, 1, side));
            check(plan.width == side && plan.length == side, "the city of " + side);
            check(guards(plan).isEmpty(), "no guards in the city of " + side);
            check(plan.npcs.stream().allMatch(spot -> spot.key().equals(spot.id())), "same keys as before in the city of " + side);
        }
    }
}
