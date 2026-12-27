package io.github.felipebfranco.soberania.companheiros.entity;

import io.github.felipebfranco.soberania.companheiros.compat.TensuraCompat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Who answers for what a creature or a thing does. */
final class Masters {
    private static final boolean TENSURA = ModList.get().isLoaded("tensura");
    /** The mark that the shadows of the Soberania bridge carry, with their bearer. */
    private static final String SHADOW = "soberania_sombra", BEARER = "dono";

    private Masters() {}

    /** The player behind it: themselves, or the owner of the arrow, pet, subject or shadow. Null if nobody's. */
    @Nullable
    static UUID behind(@Nullable Entity from) {
        for (int i = 0; i < 5 && from != null; i++) {
            if (from instanceof Player player) return player.getUUID();
            UUID master = master(from);
            if (master == null) {
                from = from instanceof TraceableEntity made ? made.getOwner() : null;
                continue;
            }
            // The master may be a creature with a master of its own, or a player who is not here.
            Entity body = from.level() instanceof ServerLevel level ? level.getEntity(master) : null;
            if (body == null || body == from) return master;
            from = body;
        }
        return null;
    }

    @Nullable
    private static UUID master(Entity of) {
        if (of.getPersistentData().contains(SHADOW)) {
            CompoundTag mark = of.getPersistentData().getCompound(SHADOW);
            if (mark.hasUUID(BEARER)) return mark.getUUID(BEARER);
        }
        if (of instanceof OwnableEntity pet && pet.getOwnerUUID() != null) return pet.getOwnerUUID();
        return TENSURA && of instanceof LivingEntity living ? TensuraCompat.master(living) : null;
    }
}
