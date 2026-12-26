package io.github.felipebfranco.soberania.bridge.mission;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Where each player is in each mission chain. Kept with the world, so dying does not lose it. */
public final class MissionProgress extends SavedData {
    private static final String FILE = "soberania_missoes";
    private final Map<UUID, Map<ResourceLocation, State>> players = new HashMap<>();

    /** {@code index} is the current mission; counts and target only matter while it is active. */
    public static final class State {
        public int index;
        public boolean active;
        public int[] counts = new int[0];
        public @Nullable BlockPos target;

        int count(int objective) {
            return objective < counts.length ? counts[objective] : 0;
        }

        void add(int objective, int amount) {
            if (objective >= counts.length) counts = Arrays.copyOf(counts, objective + 1);
            counts[objective] += amount;
        }
    }

    public static MissionProgress of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(MissionProgress::new, MissionProgress::load), FILE);
    }

    public State state(UUID player, ResourceLocation chain) {
        return players.computeIfAbsent(player, p -> new HashMap<>()).computeIfAbsent(chain, c -> new State());
    }

    public Map<ResourceLocation, State> states(UUID player) {
        return players.getOrDefault(player, Map.of());
    }

    private static MissionProgress load(CompoundTag tag, HolderLookup.Provider registries) {
        MissionProgress progress = new MissionProgress();
        for (String player : tag.getAllKeys()) {
            CompoundTag chains = tag.getCompound(player);
            for (String chain : chains.getAllKeys()) {
                CompoundTag saved = chains.getCompound(chain);
                State state = progress.state(UUID.fromString(player), ResourceLocation.parse(chain));
                state.index = saved.getInt("index");
                state.active = saved.getBoolean("active");
                state.counts = saved.getIntArray("counts");
                state.target = NbtUtils.readBlockPos(saved, "target").orElse(null);
            }
        }
        return progress;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        players.forEach((player, chains) -> {
            CompoundTag saved = new CompoundTag();
            chains.forEach((chain, state) -> {
                CompoundTag one = new CompoundTag();
                one.putInt("index", state.index);
                one.putBoolean("active", state.active);
                one.putIntArray("counts", state.counts);
                if (state.target != null) one.put("target", NbtUtils.writeBlockPos(state.target));
                saved.put(chain.toString(), one);
            });
            tag.put(player.toString(), saved);
        });
        return tag;
    }
}
