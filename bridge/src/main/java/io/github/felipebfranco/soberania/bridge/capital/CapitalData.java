package io.github.felipebfranco.soberania.bridge.capital;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Where the capital of this world is, and whether it is standing. Worlds older than the capital have none. */
public final class CapitalData extends SavedData {
    private static final String FILE = "soberania_capital";
    /** The ones who came with the city before this list was kept. */
    private static final List<String> FIRST_PEOPLE = List.of("rei", "capitao", "guilda", "cambista", "ferreiro", "padeiro", "alquimista", "mercador_de_mapas", "sacerdote", "taverneiro");
    private @Nullable BlockPos origin;
    private @Nullable BlockPos center;
    private @Nullable BlockPos size;
    private boolean built;
    /** Number of the last repair this city went through. See {@link CapitalRepair}. */
    private int repairs;
    /** Who already lives here, so that a version with more people only brings the new ones. */
    private final Set<String> people = new HashSet<>();

    public static CapitalData of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(CapitalData::new, CapitalData::load), FILE);
    }

    void plan(BlockPos origin, BlockPos center, BlockPos size) {
        this.origin = origin;
        this.center = center;
        this.size = size;
        built = false;
        setDirty();
    }

    void markBuilt() {
        built = true;
        repairs = CapitalSwaps.LATEST;
        setDirty();
    }

    int repairs() {
        return repairs;
    }

    void repaired(int number) {
        repairs = number;
        setDirty();
    }

    Set<String> people() {
        return people;
    }

    public boolean isPlanned() {
        return origin != null;
    }

    public boolean isBuilt() {
        return built;
    }

    /** Lowest corner of the pasted city. */
    public @Nullable BlockPos origin() {
        return origin;
    }

    /** Width, height and length of the city this world was given. */
    public @Nullable BlockPos size() {
        return size;
    }

    /** Middle of the plaza. */
    public @Nullable BlockPos center() {
        return center;
    }

    /** Ground covered by the city, from bedrock to sky, grown by {@code margin} blocks. */
    public @Nullable BoundingBox area(int margin) {
        return origin == null || size == null ? null : new BoundingBox(origin.getX() - margin, Integer.MIN_VALUE, origin.getZ() - margin,
            origin.getX() + size.getX() - 1 + margin, Integer.MAX_VALUE, origin.getZ() + size.getZ() - 1 + margin);
    }

    private static CapitalData load(CompoundTag tag, HolderLookup.Provider registries) {
        CapitalData data = new CapitalData();
        data.origin = NbtUtils.readBlockPos(tag, "origin").orElse(null);
        data.center = NbtUtils.readBlockPos(tag, "center").orElse(null);
        data.size = NbtUtils.readBlockPos(tag, "size").orElse(null);
        data.built = tag.getBoolean("built");
        data.repairs = tag.getInt("repairs");
        if (tag.contains("people")) tag.getList("people", Tag.TAG_STRING).forEach(id -> data.people.add(id.getAsString()));
        else if (data.built) data.people.addAll(FIRST_PEOPLE);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if (origin != null) tag.put("origin", NbtUtils.writeBlockPos(origin));
        if (center != null) tag.put("center", NbtUtils.writeBlockPos(center));
        if (size != null) tag.put("size", NbtUtils.writeBlockPos(size));
        tag.putBoolean("built", built);
        tag.putInt("repairs", repairs);
        ListTag ids = new ListTag();
        people.stream().sorted().forEach(id -> ids.add(StringTag.valueOf(id)));
        tag.put("people", ids);
        return tag;
    }
}
