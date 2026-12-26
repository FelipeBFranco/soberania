package io.github.felipebfranco.soberania.bridge.shadow;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** A shadow out in the world. */
final class RaisedShadow {
    final UUID owner;
    final int slot;
    final Shadow shadow;
    final Mob mob;
    /** How much stronger than in life its hits are. */
    final float strength;
    /** Until this server tick it is still coming out of the ground: it does nothing and nothing hurts it. */
    final int risenAt;
    /** Null while there is nobody to fight. */
    @Nullable LivingEntity foe;
    /** When it last hurt somebody, or met the foe it has now. */
    int lastBlow;
    boolean risen;

    RaisedShadow(UUID owner, int slot, Shadow shadow, Mob mob, float strength, int risenAt) {
        this.owner = owner;
        this.slot = slot;
        this.shadow = shadow;
        this.mob = mob;
        this.strength = strength;
        this.risenAt = risenAt;
    }
}
