package io.github.felipebfranco.soberania.bridge.shadow;

import net.minecraft.world.entity.Entity;

import java.util.UUID;

/** For the rest of the mod: whose side a creature is on. */
public final class Ties {
    private Ties() {}

    /** The player, the allies, and everything that belongs to any of them: shadows, subjects, companions, pets and the people of a friendly colony. */
    public static boolean isFriend(UUID player, Entity other) {
        return ShadowTies.isFriend(player, other);
    }
}
