package io.github.felipebfranco.soberania.bridge.shadow;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The shadow legion of one player: every kind of creature killed, who is in each slot, and who is still coming back. One file each, with
 * the world's data, so neither death nor a restart touches it.
 */
public final class Legion extends SavedData {
    private static final Factory<Legion> FACTORY = new Factory<>(Legion::new, Legion::load, null);

    /** One place in the team. The life stays with the place, so that changing who is in it heals nobody. */
    static final class Slot {
        @Nullable ResourceLocation type;
        float life = 1;
        /** Ticks until it can be used, counted only while the bearer plays. */
        int wait;
        /** The one here died in the bearer's place. */
        boolean locked;
    }

    private final Map<ResourceLocation, Shadow> known = new LinkedHashMap<>();
    /** Creatures that died in the bearer's place: ticks until any slot can have them. */
    private final Map<ResourceLocation, Integer> locks = new HashMap<>();
    private final Slot[] slots = new Slot[ShadowRules.MAX_SLOTS];
    private int chosen;

    private Legion() {
        for (int i = 0; i < slots.length; i++) slots[i] = new Slot();
    }

    public static Legion of(MinecraftServer server, UUID player) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "soberania_sombras_" + player);
    }

    public Collection<Shadow> known() {
        return Collections.unmodifiableCollection(known.values());
    }

    @Nullable
    public Shadow known(@Nullable ResourceLocation type) {
        return type == null ? null : known.get(type);
    }

    /** False when there is no room for one more kind. */
    public boolean add(Shadow shadow, int limit) {
        Shadow before = known.get(shadow.type());
        if (before == null && known.size() >= limit) return false;
        known.put(shadow.type(), before == null ? shadow : before.mergedWith(shadow));
        setDirty();
        return true;
    }

    Slot slot(int index) {
        return slots[index];
    }

    /** Who is in a slot, or null when it is empty or its mod is gone. */
    @Nullable
    public Shadow in(int index) {
        ResourceLocation type = slots[index].type;
        return type != null && BuiltInRegistries.ENTITY_TYPE.containsKey(type) ? known.get(type) : null;
    }

    int chosen() {
        return chosen;
    }

    void choose(int index) {
        chosen = Mth.clamp(index, 0, slots.length - 1);
        setDirty();
    }

    int lockOf(@Nullable ResourceLocation type) {
        return type == null ? 0 : locks.getOrDefault(type, 0);
    }

    void lock(ResourceLocation type, int ticks) {
        locks.merge(type, ticks, Math::max);
        setDirty();
    }

    boolean[] bosses() {
        boolean[] bosses = new boolean[slots.length];
        for (int i = 0; i < bosses.length; i++) {
            Shadow shadow = in(i);
            bosses[i] = shadow != null && shadow.boss();
        }
        return bosses;
    }

    /** Some time of the bearer's play went by. */
    void pass(int ticks, boolean[] out) {
        boolean changed = !locks.isEmpty();
        locks.replaceAll((type, left) -> left - ticks);
        locks.values().removeIf(left -> left <= 0);
        for (int i = 0; i < slots.length; i++) {
            Slot slot = slots[i];
            if (slot.wait > 0) {
                changed = true;
                slot.wait = Math.max(0, slot.wait - ticks);
                if (slot.wait == 0) {
                    slot.locked = false;
                    slot.life = 1;
                }
            } else if (!out[i] && slot.life < 1) {
                changed = true;
                slot.life = Math.min(1, slot.life + ShadowRules.RECOVERY * ticks / ShadowRules.TICKS);
            }
        }
        if (changed) setDirty();
    }

    /** For testing. */
    void reset() {
        locks.clear();
        for (Slot slot : slots) {
            slot.wait = 0;
            slot.locked = false;
            slot.life = 1;
        }
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag creatures = new ListTag();
        known.values().forEach(shadow -> creatures.add(shadow.save()));
        tag.put("criaturas", creatures);
        ListTag places = new ListTag();
        for (Slot slot : slots) {
            CompoundTag one = new CompoundTag();
            if (slot.type != null) one.putString("tipo", slot.type.toString());
            one.putFloat("vida", slot.life);
            one.putInt("espera", slot.wait);
            one.putBoolean("preso", slot.locked);
            places.add(one);
        }
        tag.put("espacos", places);
        CompoundTag locked = new CompoundTag();
        locks.forEach((type, left) -> locked.putInt(type.toString(), left));
        tag.put("presas", locked);
        tag.putInt("escolhido", chosen);
        return tag;
    }

    private static Legion load(CompoundTag tag, HolderLookup.Provider provider) {
        Legion legion = new Legion();
        ListTag creatures = tag.getList("criaturas", Tag.TAG_COMPOUND);
        for (int i = 0; i < creatures.size(); i++) {
            Shadow shadow = Shadow.load(creatures.getCompound(i));
            if (shadow != null) legion.known.put(shadow.type(), shadow);
        }
        ListTag places = tag.getList("espacos", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(places.size(), legion.slots.length); i++) {
            CompoundTag one = places.getCompound(i);
            Slot slot = legion.slots[i];
            slot.type = one.contains("tipo") ? ResourceLocation.tryParse(one.getString("tipo")) : null;
            slot.life = Mth.clamp(one.getFloat("vida"), 0, 1);
            slot.wait = Math.max(0, one.getInt("espera"));
            slot.locked = one.getBoolean("preso") && slot.wait > 0;
        }
        CompoundTag locked = tag.getCompound("presas");
        for (String key : locked.getAllKeys()) {
            ResourceLocation type = ResourceLocation.tryParse(key);
            if (type != null) legion.locks.put(type, locked.getInt(key));
        }
        legion.chosen = Mth.clamp(tag.getInt("escolhido"), 0, legion.slots.length - 1);
        return legion;
    }
}
